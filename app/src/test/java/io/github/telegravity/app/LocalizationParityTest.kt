package io.github.telegravity.app

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the English/Russian resource contract: every translatable English string or plural has
 * a Russian counterpart with the same format placeholders. Missing translations fall back
 * silently at runtime, so only a source-level check can catch them in CI.
 */
class LocalizationParityTest {

    @Test
    fun everyEnglishResourceHasARussianTranslationWithMatchingPlaceholders() {
        val root = repoRoot()
        val englishFiles = root.walkTopDown()
            .onEnter { it.name != "build" && it.name != ".gradle" }
            .filter { it.isFile && it.path.replace('\\', '/').endsWith("src/main/res/values/strings.xml") }
            .toList()
        assertTrue("No string resources found under $root", englishFiles.size >= 5)

        val problems = englishFiles.flatMap { english ->
            val moduleDir = english.parentFile?.parentFile
                ?: return@flatMap listOf("${english.path}: cannot locate the module directory")
            val russian = File(moduleDir, "values-ru/strings.xml")
            if (!russian.isFile) {
                return@flatMap listOf("${english.path}: missing values-ru/strings.xml")
            }
            compare(parse(english), parse(russian), english)
        }

        assertEquals(problems.joinToString("\n"), emptyList<String>(), problems)
    }

    private fun compare(english: Map<String, String>, russian: Map<String, String>, file: File): List<String> =
        english.entries.flatMap { (name, englishValue) ->
            val russianValue = russian[name]
            when {
                russianValue == null -> listOf("${file.path}: $name has no Russian translation")
                placeholders(englishValue) != placeholders(russianValue) -> listOf(
                    "${file.path}: $name placeholders differ: " +
                        "${placeholders(englishValue)} vs ${placeholders(russianValue)}"
                )
                else -> emptyList()
            }
        }

    private fun placeholders(value: String): Set<String> = PLACEHOLDER.findAll(value).map { match ->
        match.groupValues[1].ifEmpty { "sequential" }
    }.toSet()

    private fun parse(file: File): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val resources = document.documentElement
        val result = linkedMapOf<String, String>()
        for (tag in listOf("string", "plurals")) {
            val nodes = resources.getElementsByTagName(tag)
            for (index in 0 until nodes.length) {
                val element = nodes.item(index)
                val name = element.attributes.getNamedItem("name")?.nodeValue
                // Language autonyms and other `translatable="false"` entries live only in the
                // default locale; Android falls back to them, so they need no counterpart.
                val translated = element.attributes.getNamedItem("translatable")?.nodeValue != "false"
                if (name != null && translated) {
                    result[name] = element.textContent
                }
            }
        }
        return result
    }

    private fun repoRoot(): File {
        val workingDir = requireNotNull(System.getProperty("user.dir")) { "user.dir is not set" }
        var current = File(workingDir).absoluteFile
        while (true) {
            if (File(current, "settings.gradle.kts").isFile) {
                return current
            }
            current = current.parentFile ?: error("Could not find the repository root from $workingDir")
        }
    }

    private companion object {
        val PLACEHOLDER = Regex("%(?:([0-9]+)\\$)?[a-zA-Z]")
    }
}
