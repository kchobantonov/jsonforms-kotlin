package com.chobantonov.jsonfroms.core.validation

import com.chobantonov.jsonfroms.core.i18n.defaultErrorTranslator
import com.chobantonov.jsonfroms.core.i18n.getCombinedErrorMessage
import com.chobantonov.jsonfroms.core.models.JsonSchema
import com.chobantonov.jsonfroms.core.models.ControlElement
import com.chobantonov.jsonfroms.core.store.ErrorTranslator
import com.chobantonov.jsonfroms.core.store.Translator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class SchemaErrorMessageTest {
    private val schema = JsonSchema(Json.parseToJsonElement("""
        {"type":"object","properties":{"certifications":{"type":"array","items":{
          "type":"object","properties":{"name":{"type":"string","minLength":1,
            "errorMessage":{"minLength":"certificateNameRequired"}}}}}}}
    """).jsonObject)
    private val data = Json.parseToJsonElement("""{"certifications":[{"name":""},{"name":""}]}""")

    @Test
    fun stringAndDefaultMessagesPreserveSeparateUnderlyingErrors() {
        val schema = JsonSchema(Json.parseToJsonElement("""
            {"type":"object","required":["name"],
              "properties":{"age":{"type":"integer","minimum":18,
                "errorMessage":"invalidAge"}},
              "errorMessage":{"_":"missingProfileField"}}
        """).jsonObject)
        val errors = OptimumCodeJsonSchemaValidator().validate(schema,
            Json.parseToJsonElement("""{"age":12}"""))
        assertEquals(2, errors.size)
        val byKeyword = errors.associateBy { it.keyword }
        assertEquals("missingProfileField", byKeyword.getValue("required").message)
        assertEquals("", byKeyword.getValue("required").instancePath)
        assertEquals("name", byKeyword.getValue("required").params["missingProperty"])
        assertEquals("invalidAge", byKeyword.getValue("minimum").message)
        assertEquals("/age", byKeyword.getValue("minimum").instancePath)
        assertEquals("error.errorMessage.invalidAge", byKeyword.getValue("minimum").params["i18nKey"])
    }

    @Test
    fun rootMessageCoversChildErrorsAndPropertyMessageOverridesRootDefault() {
        val data = Json.parseToJsonElement("""{"age":12}""")
        fun errors(authored: String) = OptimumCodeJsonSchemaValidator().validate(
            JsonSchema(Json.parseToJsonElement("""
                {"type":"object","properties":{"age":{"type":"integer","minimum":18}},
                  "errorMessage":$authored}
            """).jsonObject), data)
        val stringError = errors("\"invalidProfile\"").single()
        assertEquals("minimum", stringError.keyword)
        assertEquals("/age", stringError.instancePath)
        assertEquals("invalidProfile", stringError.message)
        assertEquals("error.errorMessage.invalidProfile", stringError.params["i18nKey"])

        val propertyError = errors("""{"properties":{"age":"ageTooLow"},"_":"invalidProfile"}""").single()
        assertEquals("ageTooLow", propertyError.message)
        assertEquals("minimum", propertyError.keyword)
        assertEquals("/age", propertyError.instancePath)
    }

    @Test
    fun rootPropertyMessageCoversAllOfChildWithoutLosingItsPath() {
        val schema = JsonSchema(Json.parseToJsonElement("""
            {"type":"object","allOf":[{"properties":{
              "age":{"type":"integer","minimum":18}}}],
              "errorMessage":{"properties":{"age":"ageTooLow"}}}
        """).jsonObject)
        val error = OptimumCodeJsonSchemaValidator().validate(schema,
            Json.parseToJsonElement("""{"age":12}""")).single()
        assertEquals("minimum", error.keyword)
        assertEquals("/age", error.instancePath)
        assertEquals("ageTooLow", error.message)
        assertEquals("error.errorMessage.ageTooLow", error.params["i18nKey"])
    }

    @Test
    fun indexedItemMessagesOverrideOuterPropertyMessage() {
        val schema = JsonSchema(Json.parseToJsonElement("""
            {"type":"object","properties":{"orders":{"type":"array",
              "items":{"type":"object","properties":{"qty":{"type":"integer","minimum":1}}},
              "errorMessage":{"items":["firstOrderInvalid","secondOrderInvalid"]}}},
              "errorMessage":{"properties":{"orders":"ordersInvalid"}}}
        """).jsonObject)
        val errors = OptimumCodeJsonSchemaValidator().validate(schema,
            Json.parseToJsonElement("""{"orders":[{"qty":0},{"qty":0}]}"""))
        assertEquals(2, errors.size)
        val byPath = errors.associateBy { it.instancePath }
        assertEquals("firstOrderInvalid", byPath.getValue("/orders/0/qty").message)
        assertEquals("secondOrderInvalid", byPath.getValue("/orders/1/qty").message)
        assertEquals(listOf("minimum", "minimum"), errors.map { it.keyword })
        assertEquals("error.errorMessage.secondOrderInvalid",
            byPath.getValue("/orders/1/qty").params["i18nKey"])
    }

    @Test
    fun dependencyMessageUsesTriggerPropertyForEachMissingControl() {
        val schema = JsonSchema(Json.parseToJsonElement("""
            {"${'$'}schema":"http://json-schema.org/draft-07/schema#","type":"object",
              "properties":{"purchaseOrder":{"type":"string"},
                "billingAddress":{"type":"string"},"billingCity":{"type":"string"}},
              "dependencies":{"purchaseOrder":["billingAddress","billingCity"]},
              "errorMessage":{"dependencies":{"purchaseOrder":"billingDetailsRequired"}}}
        """).jsonObject)
        val errors = OptimumCodeJsonSchemaValidator().validate(schema,
            Json.parseToJsonElement("""{"purchaseOrder":"PO-123"}"""))
        assertEquals(2, errors.size)
        assertEquals(listOf("dependencies", "dependencies"), errors.map { it.keyword })
        assertEquals(listOf("", ""), errors.map { it.instancePath })
        assertEquals(listOf("purchaseOrder", "purchaseOrder"), errors.map { it.params["property"] })
        assertEquals(listOf("billingDetailsRequired", "billingDetailsRequired"), errors.map { it.message })
        assertEquals(listOf("error.errorMessage.billingDetailsRequired"),
            errors.mapNotNull { it.params["i18nKey"] }.distinct())
    }

    @Test
    fun objectLevelRequiredAndPropertyMessagesKeepTheirOriginalErrors() {
        val schema = JsonSchema(Json.parseToJsonElement("""
            {"type":"object","properties":{"spoken":{"type":"object",
              "properties":{"nickname":{"type":"string","minLength":2},
                "age":{"type":"integer","minimum":16},
                "postcode":{"type":"string","pattern":"^[0-9]{4}$"}},
              "required":["nickname"],
              "errorMessage":{"required":{"nickname":"nicknameRequired"},
                "properties":{"age":"tooYoung","postcode":"A postcode is four digits."}}
            }}}
        """).jsonObject)
        val errors = OptimumCodeJsonSchemaValidator().validate(schema,
            Json.parseToJsonElement("""{"spoken":{"age":12,"postcode":"12"}}"""))
        val byKeyword = errors.associateBy { it.keyword }
        assertEquals(3, errors.size)
        assertEquals("nicknameRequired", byKeyword.getValue("required").message)
        assertEquals("nickname", byKeyword.getValue("required").params["missingProperty"])
        assertEquals("/spoken", byKeyword.getValue("required").instancePath)
        assertEquals("error.errorMessage.nicknameRequired",
            byKeyword.getValue("required").params["i18nKey"])
        assertEquals("tooYoung", byKeyword.getValue("minimum").message)
        assertEquals("/spoken/age", byKeyword.getValue("minimum").instancePath)
        assertEquals("error.errorMessage.tooYoung",
            byKeyword.getValue("minimum").params["i18nKey"])
        assertEquals("A postcode is four digits.", byKeyword.getValue("pattern").message)
        assertEquals("/spoken/postcode", byKeyword.getValue("pattern").instancePath)
    }

    @Test
    fun preservesIndividualKeywordPathsAndProvidesBusinessMessageKey() {
        val errors = OptimumCodeJsonSchemaValidator().validate(schema, data)
        assertEquals(listOf("/certifications/0/name", "/certifications/1/name"),
            errors.map(ErrorObject::instancePath))
        assertEquals(listOf("minLength", "minLength"), errors.map(ErrorObject::keyword))
        assertEquals(listOf("certificateNameRequired", "certificateNameRequired"),
            errors.map(ErrorObject::message))
        assertEquals(listOf("error.errorMessage.certificateNameRequired"),
            errors.mapNotNull { it.params["i18nKey"] }.distinct())
    }

    @Test
    fun defaultTranslatorUsesCatalogAndFallsBackToSchemaMessage() {
        val error = OptimumCodeJsonSchemaValidator().validate(schema, data).first()
        val bulgarian = Translator { key, fallback, _ ->
            if (key == "error.errorMessage.certificateNameRequired")
                "Въведете името, отпечатано на сертификата." else fallback
        }
        assertEquals("Въведете името, отпечатано на сертификата.",
            defaultErrorTranslator.translate(error, bulgarian, null))
        assertEquals("certificateNameRequired",
            defaultErrorTranslator.translate(error, Translator { _, fallback, _ -> fallback }, null))
    }

    @Test
    fun controlCustomAndKeywordOverridesPrecedeSchemaMessage() {
        val error = OptimumCodeJsonSchemaValidator().validate(schema, data).first()
        val control = ControlElement("#/properties/certifications/items/properties/name", i18n = "certificate.name")
        fun translate(values: Map<String, String>) = Translator { key, fallback, _ -> values[key] ?: fallback }
        fun message(values: Map<String, String>, callback: ErrorTranslator = defaultErrorTranslator) =
            getCombinedErrorMessage(listOf(error), callback, translate(values),
                uiSchema = control, path = "certifications.0.name")

        assertEquals("All name errors", message(mapOf(
            "certificate.name.error.custom" to "All name errors",
            "certificate.name.error.minLength" to "Field keyword",
        )))
        assertEquals("Field keyword", message(mapOf(
            "certificate.name.error.minLength" to "Field keyword",
            "error.minLength" to "Global keyword",
        )))
        assertEquals("Global keyword", message(mapOf("error.minLength" to "Global keyword")))
        assertEquals("Business wording", message(mapOf(
            "error.errorMessage.certificateNameRequired" to "Business wording",
        )))
        val callback = ErrorTranslator { _, _, _ -> "Host callback" }
        assertEquals("Host callback", message(mapOf("error.minLength" to "Global keyword"), callback))
        assertEquals("All name errors", message(mapOf(
            "certificate.name.error.custom" to "All name errors",
        ), callback))
    }
}
