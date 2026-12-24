package dev.pyktstudio.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import dev.pyktstudio.theme.IdeColors

private val PYTHON_KEYWORDS = setOf(
    "def", "class", "return", "if", "elif", "else", "for", "while",
    "in", "not", "and", "or", "import", "from", "as", "try", "except",
    "finally", "with", "pass", "break", "continue", "lambda", "yield",
    "True", "False", "None", "async", "await", "raise", "global"
)

private val PYTHON_BUILTINS = setOf(
    "print", "len", "range", "sum", "min", "max", "round", "abs",
    "sorted", "reversed", "enumerate", "zip", "list", "dict", "set",
    "tuple", "int", "float", "str", "bool", "type", "input", "open"
)

private val TOKEN_REGEX = Regex(
    """(#.*$)|(\"\"\"[\s\S]*?\"\"\"|'''[\s\S]*?''')|(\"(?:\\.|[^\"\\])*\"|'(?:\\.|[^'\\])*')|(\b\d+(?:\.\d+)?\b)|(\b[A-Za-z_][A-Za-z0-9_]*\b)""",
    setOf(RegexOption.MULTILINE)
)

class PythonVisualTransformation(private val colors: IdeColors) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = highlightPython(text.text, colors)
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

fun highlightPython(source: String, colors: IdeColors): AnnotatedString {
    val builder = AnnotatedString.Builder(source)
    var lastDefKeywordEnd = -1

    TOKEN_REGEX.findAll(source).forEach { match ->
        val range = match.range
        val token = match.value

        when {
            match.groupValues[1].isNotEmpty() -> {
                builder.addStyle(SpanStyle(color = colors.comment), range.first, range.last + 1)
            }
            match.groupValues[2].isNotEmpty() || match.groupValues[3].isNotEmpty() -> {
                builder.addStyle(SpanStyle(color = colors.stringLit), range.first, range.last + 1)
            }
            match.groupValues[4].isNotEmpty() -> {
                builder.addStyle(SpanStyle(color = colors.numberLit), range.first, range.last + 1)
            }
            token in PYTHON_KEYWORDS -> {
                builder.addStyle(SpanStyle(color = colors.keyword), range.first, range.last + 1)
                if (token == "def" || token == "class") {
                    lastDefKeywordEnd = range.last + 1
                }
            }
            token in PYTHON_BUILTINS -> {
                builder.addStyle(SpanStyle(color = colors.builtin), range.first, range.last + 1)
            }
            lastDefKeywordEnd != -1 && range.first in lastDefKeywordEnd..(lastDefKeywordEnd + 4) -> {
                builder.addStyle(SpanStyle(color = colors.functionName), range.first, range.last + 1)
                lastDefKeywordEnd = -1
            }
        }
    }
    return builder.toAnnotatedString()
}
