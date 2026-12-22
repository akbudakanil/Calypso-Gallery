package org.fossify.gallery.activities

import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.gallery.R
import org.fossify.gallery.databinding.ActivityPrivacyPolicyBinding

class PrivacyPolicyActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityPrivacyPolicyBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        binding.privacyPolicyToolbar.title = getString(org.fossify.commons.R.string.privacy_policy)
        val rawMarkdown = resources.openRawResource(R.raw.privacy_policy)
            .bufferedReader()
            .use { it.readText() }
        binding.privacyPolicyText.text = renderPrivacyPolicyMarkdown(rawMarkdown)
        binding.privacyPolicyText.setTextColor(getProperTextColor())
        binding.privacyPolicyText.setLinkTextColor(getProperPrimaryColor())

        setupEdgeToEdge(
            padTopSystem = listOf(binding.privacyPolicyAppbar),
            padBottomSystem = listOf(binding.privacyPolicyScrollView),
        )
        setupMaterialScrollListener(binding.privacyPolicyScrollView, binding.privacyPolicyAppbar)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.privacyPolicyAppbar, NavigationIcon.Arrow)
    }

    private fun renderPrivacyPolicyMarkdown(markdown: String): CharSequence {
        val builder = SpannableStringBuilder()
        val lines = markdown.replace("\r\n", "\n").trimEnd().split('\n')

        lines.forEachIndexed { index, rawLine ->
            appendMarkdownLine(builder, rawLine)
            if (index < lines.lastIndex) {
                builder.append('\n')
            }
        }
        return builder
    }

    private fun appendMarkdownLine(builder: SpannableStringBuilder, rawLine: String) {
        when {
            rawLine.startsWith(H1_PREFIX) -> {
                val start = builder.length
                appendInlineMarkdown(builder, rawLine.removePrefix(H1_PREFIX))
                builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                builder.setSpan(RelativeSizeSpan(H1_SCALE), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            rawLine.startsWith(H2_PREFIX) -> {
                val start = builder.length
                appendInlineMarkdown(builder, rawLine.removePrefix(H2_PREFIX))
                builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                builder.setSpan(RelativeSizeSpan(H2_SCALE), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            rawLine.startsWith(BULLET_PREFIX) -> {
                builder.append(BULLET_CHAR)
                appendInlineMarkdown(builder, rawLine.removePrefix(BULLET_PREFIX))
            }
            else -> appendInlineMarkdown(builder, rawLine)
        }
    }

    private fun appendInlineMarkdown(builder: SpannableStringBuilder, line: String) {
        val normalized = normalizeLinks(line).replace("`", "")
        var cursor = 0
        BOLD_REGEX.findAll(normalized).forEach { match ->
            builder.append(normalized.substring(cursor, match.range.first))
            val start = builder.length
            builder.append(match.groupValues[1])
            builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            cursor = match.range.last + 1
        }
        builder.append(normalized.substring(cursor))
    }

    private fun normalizeLinks(line: String): String {
        return LINK_REGEX.replace(line) { match ->
            val label = match.groupValues[1]
            val url = match.groupValues[2]
            when {
                !url.startsWith(HTTP_PREFIX) && !url.startsWith(HTTPS_PREFIX) -> label
                url.contains(label) -> url
                else -> "$label ($url)"
            }
        }
    }

    private companion object {
        const val H1_PREFIX = "# "
        const val H2_PREFIX = "## "
        const val BULLET_PREFIX = "- "
        const val BULLET_CHAR = "• "
        const val HTTP_PREFIX = "http://"
        const val HTTPS_PREFIX = "https://"
        const val H1_SCALE = 1.35f
        const val H2_SCALE = 1.12f
        val LINK_REGEX = Regex("""\[([^]]+)]\(([^)]+)\)""")
        val BOLD_REGEX = Regex("""\*\*([^*]+)\*\*""")
    }
}
