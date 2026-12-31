package phanan.koel.app

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The wording in strings.xml, read without Android. */
object EnglishTexts : Texts {
    private val resources = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/values/strings.xml")).documentElement

    private val strings = elements(resources, "string").associate { it.getAttribute("name") to it.unescapedText }

    private val plurals = elements(resources, "plurals").associate { plural ->
        plural.getAttribute("name") to elements(plural, "item").associate { it.getAttribute("quantity") to it.unescapedText }
    }

    private val stringNames = names(R.string::class.java)
    private val pluralNames = names(R.plurals::class.java)

    override fun get(id: Int, vararg arguments: Any): String {
        val text = strings.getValue(stringNames.getValue(id))
        return if (arguments.isEmpty()) text else text.format(*arguments)
    }

    override fun count(id: Int, count: Int): String =
        plurals.getValue(pluralNames.getValue(id)).getValue(if (count == 1) "one" else "other").format(count)

    private val Element.unescapedText get() = textContent.replace("\\'", "'").replace("\\\"", "\"")

    private fun elements(parent: Element, tag: String): List<Element> {
        val nodes = parent.getElementsByTagName(tag)
        return List(nodes.length) { nodes.item(it) as Element }
    }

    private fun names(resourceClass: Class<*>): Map<Int, String> = resourceClass.fields.associate { it.getInt(null) to it.name }
}
