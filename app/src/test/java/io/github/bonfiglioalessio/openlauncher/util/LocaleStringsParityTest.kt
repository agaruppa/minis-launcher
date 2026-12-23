package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Guards the translation files against drift: every locale must define exactly the
 * same string/plural names as the default `values/strings.xml` and must keep every
 * format specifier (%1$s, %1$d, %s, %d, %%) of the English source.
 *
 * The test reads the XML files straight from the module directory so it runs on the
 * plain JVM without Android resources. If the resource folder cannot be found the
 * test is skipped instead of failing the build.
 */
class LocaleStringsParityTest {

    private val locales = listOf("values", "values-es", "values-it", "values-pt-rBR", "values-ru")

    private fun resDir(): File? {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            val candidates = listOf(
                File(dir, "src/main/res"),
                File(dir, "app/src/main/res"),
            )
            candidates.firstOrNull { File(it, "values/strings.xml").isFile }?.let { return it }
            dir = dir?.parentFile ?: return null
        }
        return null
    }

    private class Entry(
        val isPlural: Boolean,
        val text: String,
        val items: Map<String, String>,
    ) {
        val quantities: List<String> get() = items.keys.toList()
    }

    private fun parse(file: File): Map<String, Entry> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val out = LinkedHashMap<String, Entry>()
        val root = doc.documentElement
        var node = root.firstChild
        while (node != null) {
            if (node is Element) {
                val name = node.getAttribute("name")
                when (node.tagName) {
                    "string" -> out[name] = Entry(false, node.textContent, emptyMap())
                    "plurals" -> {
                        val items = node.getElementsByTagName("item")
                        val map = LinkedHashMap<String, String>()
                        for (i in 0 until items.length) {
                            val item = items.item(i) as Element
                            map[item.getAttribute("quantity")] = item.textContent
                        }
                        out[name] = Entry(true, map.values.joinToString("\n"), map)
                    }
                }
            }
            node = node.nextSibling
        }
        return out
    }

    private fun specifiers(text: String): List<String> =
        Regex("""%(?:\d+\$)?[a-zA-Z%]""").findAll(text).map { it.value }.sorted().toList()

    @Test
    fun `every locale has the same keys and format specifiers as the default strings`() {
        val res = resDir()
        if (res == null) {
            println("LocaleStringsParityTest skipped: resource directory not found")
            return
        }
        val base = parse(File(res, "values/strings.xml"))
        assertTrue("base strings.xml is empty", base.size > 100)

        for (locale in locales.drop(1)) {
            val file = File(res, "$locale/strings.xml")
            assertTrue("missing $locale/strings.xml", file.isFile)
            val current = parse(file)

            val missing = base.keys.filter { it !in current }
            val extra = current.keys.filter { it !in base }
            assertEquals("$locale is missing keys", emptyList<String>(), missing)
            assertEquals("$locale has keys that values/ does not", emptyList<String>(), extra)

            for ((name, baseEntry) in base) {
                val entry = current[name] ?: continue
                assertEquals("$locale: $name kind differs", baseEntry.isPlural, entry.isPlural)
                if (!baseEntry.isPlural) {
                    assertEquals(
                        "$locale: $name format specifiers differ",
                        specifiers(baseEntry.text),
                        specifiers(entry.text),
                    )
                    continue
                }
                // Plurals: every quantity of the English source must exist and keep its
                // specifiers; extra CLDR quantities (few/many) follow the `other` shape.
                val otherShape = specifiers(baseEntry.items["other"] ?: baseEntry.text)
                for ((quantity, baseText) in baseEntry.items) {
                    val localText = entry.items[quantity]
                    assertTrue("$locale: $name lacks the '$quantity' quantity", localText != null)
                    assertEquals(
                        "$locale: $name ($quantity) format specifiers differ",
                        specifiers(baseText),
                        specifiers(localText ?: ""),
                    )
                }
                for ((quantity, localText) in entry.items) {
                    if (quantity in baseEntry.items) continue
                    assertEquals(
                        "$locale: $name ($quantity) format specifiers differ",
                        otherShape,
                        specifiers(localText),
                    )
                }
            }
        }
    }

    @Test
    fun `no string name is declared twice inside one file`() {
        val res = resDir() ?: return
        for (locale in locales) {
            val text = File(res, "$locale/strings.xml").readText()
            val names = Regex("""<(?:string|plurals)\s+name="([^"]+)"""").findAll(text)
                .map { it.groupValues[1] }.toList()
            val duplicates = names.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
            assertEquals("$locale declares duplicate names", emptySet<String>(), duplicates)
        }
    }

    @Test
    fun `pt-BR plurals carry the CLDR many quantity`() {
        val res = resDir() ?: return
        val pt = parse(File(res, "values-pt-rBR/strings.xml"))
        val plurals = pt.filterValues { it.isPlural }
        assertTrue("expected plurals in pt-BR", plurals.isNotEmpty())
        for ((name, entry) in plurals) {
            assertTrue("pt-BR: $name lacks 'one'", entry.quantities.contains("one"))
            assertTrue("pt-BR: $name lacks 'many'", entry.quantities.contains("many"))
            assertTrue("pt-BR: $name lacks 'other'", entry.quantities.contains("other"))
        }
    }
}
