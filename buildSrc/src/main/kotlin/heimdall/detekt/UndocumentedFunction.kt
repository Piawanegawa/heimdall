package heimdall.detekt

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtNamedFunction

/** Requires a summary and parameter documentation on production functions and documents explicit return values. */
class UndocumentedFunction(
    config: Config,
) : Rule(config, "Production functions must document their summary, parameters, and explicit return values.") {
    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)

        if (!function.isProductionDeclaration()) return

        val kdoc = function.docComment
        if (kdoc == null) {
            report(Finding(Entity.from(function), "Function '${function.name}' is missing KDoc."))
            return
        }

        if (!kdoc.hasSummary()) {
            report(Finding(Entity.from(function), "Function '${function.name}' is missing a KDoc summary."))
        }
        function.valueParameters
            .mapNotNull { parameter -> parameter.name }
            .filterNot { parameterName -> kdoc.hasParameterDescription(parameterName) }
            .forEach { parameterName ->
                report(
                    Finding(
                        Entity.from(function),
                        "Function '${function.name}' is missing a KDoc @param description for '$parameterName'.",
                    ),
                )
            }
        if (function.requiresReturnDocumentation() && !kdoc.hasReturnDescription()) {
            report(Finding(Entity.from(function), "Function '${function.name}' is missing a KDoc @return description."))
        }
    }

    private fun KtNamedFunction.requiresReturnDocumentation(): Boolean {
        val returnType = typeReference?.text?.replace(" ", "") ?: return false
        return returnType != "Unit" && returnType != "kotlin.Unit"
    }

    private fun org.jetbrains.kotlin.kdoc.psi.api.KDoc.hasReturnDescription(): Boolean =
        bodyLines().any { line ->
            line.startsWith("@return") && line.removePrefix("@return").isNotBlank()
        }

    private fun org.jetbrains.kotlin.kdoc.psi.api.KDoc.hasParameterDescription(parameterName: String): Boolean =
        bodyLines().any { line ->
            if (!line.startsWith("@param")) {
                false
            } else {
                val tagContent = line.removePrefix("@param").trimStart()
                val documentedName = tagContent.takeWhile { character -> !character.isWhitespace() }
                documentedName == parameterName && tagContent.removePrefix(documentedName).isNotBlank()
            }
        }

    private fun org.jetbrains.kotlin.kdoc.psi.api.KDoc.hasSummary(): Boolean =
        bodyLines()
            .takeWhile { line -> line.isEmpty() || !line.startsWith('@') }
            .any(String::isNotBlank)

    private fun org.jetbrains.kotlin.kdoc.psi.api.KDoc.bodyLines(): List<String> {
        val body = text.substringAfter("/**").substringBeforeLast("*/")
        return body
            .lineSequence()
            .map { line -> line.trim().removePrefix("*").trimStart() }
            .toList()
    }

    private fun KtNamedFunction.isProductionDeclaration(): Boolean {
        val sourcePath = containingKtFile.virtualFilePath.replace('\\', '/')
        return "/src/main/kotlin/" in sourcePath && parent !is KtBlockExpression
    }
}

/** Registers Heimdall's documentation rules with Detekt. */
class HeimdallRuleSetProvider : RuleSetProvider {
    override val ruleSetId = RuleSetId("heimdall")

    override fun instance(): RuleSet = RuleSet(ruleSetId, listOf(::UndocumentedFunction))
}
