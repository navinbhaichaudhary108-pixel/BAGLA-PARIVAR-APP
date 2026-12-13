package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FamilyBusiness
import com.example.data.FamilyMember
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinEditorialHeadingFamily
import com.example.ui.theme.NotoSansGujaratiFamily

internal sealed interface EditorialMarkdownBlock {
    data class Heading(val level: Int, val text: String) : EditorialMarkdownBlock
    data class BulletItem(val depth: Int, val text: String) : EditorialMarkdownBlock
    data class NumberedItem(val depth: Int, val marker: String, val text: String) : EditorialMarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : EditorialMarkdownBlock
    data class Quote(val text: String) : EditorialMarkdownBlock
    data class Paragraph(val text: String) : EditorialMarkdownBlock
    data object Divider : EditorialMarkdownBlock
}

private val HEADING_LINE_REGEX = Regex("^\\s{0,3}(#{1,4})\\s+(.+?)\\s*#*$")
private val DIVIDER_LINE_REGEX = Regex("^\\s*(?:[-*_]{3,}|[—─━]{3,})\\s*$")
private val BULLET_LINE_REGEX = Regex("^(\\s*)(?:[-*+•○])\\s+(.*)$")
private val NUMBERED_LINE_REGEX = Regex("^(\\s*)([0-9૦-૯]+[.)])\\s+(.*)$")
private val QUOTE_LINE_REGEX = Regex("^\\s*>\\s?(.*)$")
private val TABLE_SEPARATOR_CELL_REGEX = Regex("^:?-{2,}:?$")
private val LATIN_NUMERIC_RUN_REGEX = Regex("[A-Za-z0-9][A-Za-z0-9.,/:+%&@#\\-()'\" ]*[A-Za-z0-9)%]|[A-Za-z0-9]+")
private val PHONE_HIGHLIGHT_REGEX = Regex("""(?:\+?91[\s\-]?)?[6-9૦-૯][\d૦-૯\s\-]{8,13}[\d૦-૯]""")

private fun isTableRowLine(line: String): Boolean {
    val trimmed = line.trim()
    if (!trimmed.contains('|')) return false
    val pipeCount = trimmed.count { it == '|' }
    return pipeCount >= 2 || (trimmed.startsWith('|') && trimmed.endsWith('|'))
}

private fun splitTableCells(line: String): List<String> {
    var s = line.trim()
    if (s.startsWith('|')) s = s.drop(1)
    if (s.endsWith('|')) s = s.dropLast(1)
    return s.split('|').map { it.trim() }
}

private fun isTableSeparatorLine(line: String): Boolean {
    if (!line.contains('|') && !line.contains('-')) return false
    val cells = splitTableCells(line)
    return cells.isNotEmpty() && cells.all { cell ->
        val cleaned = cell.trim()
        cleaned.isNotEmpty() && TABLE_SEPARATOR_CELL_REGEX.matches(cleaned)
    }
}

internal fun parseEditorialMarkdown(markdown: String): List<EditorialMarkdownBlock> {
    if (markdown.isBlank()) return emptyList()
    val lines = markdown.replace("\r\n", "\n").replace("\r", "\n").lines()
    val blocks = mutableListOf<EditorialMarkdownBlock>()
    var i = 0

    while (i < lines.size) {
        val rawLine = lines[i]
        val trimmed = rawLine.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // 1. Horizontal Divider (---, ***, ___)
        if (DIVIDER_LINE_REGEX.matches(trimmed)) {
            blocks.add(EditorialMarkdownBlock.Divider)
            i++
            continue
        }

        // 2. Markdown Pipe Table (header row + separator row + 0..N data rows)
        if (isTableRowLine(rawLine) && i + 1 < lines.size && isTableSeparatorLine(lines[i + 1])) {
            val headers = splitTableCells(rawLine)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && isTableRowLine(lines[i]) && !isTableSeparatorLine(lines[i])) {
                val rawCells = splitTableCells(lines[i])
                val normalized = List(headers.size) { col -> rawCells.getOrElse(col) { "" } }
                rows.add(normalized)
                i++
            }
            blocks.add(EditorialMarkdownBlock.Table(headers = headers, rows = rows))
            continue
        }

        // 3. Heading (#, ##, ###, ####)
        val headingMatch = HEADING_LINE_REGEX.matchEntire(rawLine)
        if (headingMatch != null) {
            val level = headingMatch.groupValues[1].length.coerceIn(1, 4)
            val content = headingMatch.groupValues[2].trim()
            blocks.add(EditorialMarkdownBlock.Heading(level = level, text = content))
            i++
            continue
        }

        // 4. Blockquote (> ...)
        val quoteMatch = QUOTE_LINE_REGEX.matchEntire(rawLine)
        if (quoteMatch != null) {
            val quoteLines = mutableListOf(quoteMatch.groupValues[1].trim())
            i++
            while (i < lines.size) {
                val nextQuote = QUOTE_LINE_REGEX.matchEntire(lines[i]) ?: break
                quoteLines.add(nextQuote.groupValues[1].trim())
                i++
            }
            blocks.add(EditorialMarkdownBlock.Quote(quoteLines.filter { it.isNotEmpty() }.joinToString("\n")))
            continue
        }

        // 5. Bullet List Item (with nesting depth)
        val bulletMatch = BULLET_LINE_REGEX.matchEntire(rawLine)
        if (bulletMatch != null) {
            val leadingSpaces = bulletMatch.groupValues[1].length
            val isExplicitHollow = trimmed.startsWith("○")
            val depth = when {
                isExplicitHollow -> 1
                leadingSpaces >= 4 -> 2
                leadingSpaces >= 2 -> 1
                else -> 0
            }
            blocks.add(EditorialMarkdownBlock.BulletItem(depth = depth, text = bulletMatch.groupValues[2].trim()))
            i++
            continue
        }

        // 6. Numbered List Item (1., 2., ૧., ૨.)
        val numberedMatch = NUMBERED_LINE_REGEX.matchEntire(rawLine)
        if (numberedMatch != null) {
            val leadingSpaces = numberedMatch.groupValues[1].length
            val depth = if (leadingSpaces >= 2) 1 else 0
            blocks.add(
                EditorialMarkdownBlock.NumberedItem(
                    depth = depth,
                    marker = numberedMatch.groupValues[2],
                    text = numberedMatch.groupValues[3].trim()
                )
            )
            i++
            continue
        }

        // 7. Paragraph (collect contiguous plain lines)
        val paraLines = mutableListOf(trimmed)
        i++
        while (i < lines.size) {
            val next = lines[i]
            val nextTrimmed = next.trim()
            if (nextTrimmed.isEmpty() ||
                DIVIDER_LINE_REGEX.matches(nextTrimmed) ||
                HEADING_LINE_REGEX.matches(next) ||
                BULLET_LINE_REGEX.matches(next) ||
                NUMBERED_LINE_REGEX.matches(next) ||
                QUOTE_LINE_REGEX.matches(next) ||
                (isTableRowLine(next) && i + 1 < lines.size && isTableSeparatorLine(lines[i + 1]))
            ) {
                break
            }
            paraLines.add(nextTrimmed)
            i++
        }
        blocks.add(EditorialMarkdownBlock.Paragraph(paraLines.joinToString("\n")))
    }

    return blocks
}

/**
 * Renders structured Notion-style editorial Markdown directly onto the warm cream document canvas:
 * - H2 headings: Bold Noto Serif Gujarati in dark charcoal (#1F2937)
 * - H3 headings: Bold Noto Serif Gujarati in terracotta/rust-orange (#B84A27)
 * - Nested bullet lists: Solid dark circle (•) for primary terms, indented hollow circle (○) for sub-points
 * - Horizontally scrollable Markdown tables with warm beige headers (#EFECE4) and thin borders (#E2DFD7)
 * - Crisp 1.dp horizontal dividers (#E5E2D9) between major sections
 * - Generous 1.7x line-height & letter-spacing for crisp Gujarati conjuncts (જોડાક્ષરો) & matras
 */
@Composable
fun NavinAiEditorialDocument(
    markdown: String,
    isDark: Boolean,
    matchedMembers: List<FamilyMember> = emptyList(),
    matchedBusinesses: List<FamilyBusiness> = emptyList(),
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseEditorialMarkdown(markdown) }
    val h2Color = if (isDark) Color(0xFFF3F1EA) else NavinEditorialCharcoal
    val h3Color = if (isDark) NavinEditorialTerracottaDark else NavinEditorialTerracotta
    val bodyColor = if (isDark) Color(0xFFE7ECE9) else NavinEditorialBodyInk
    val subBulletColor = if (isDark) Color(0xFFAAB8B0) else Color(0xFF4B5563)
    val dividerColor = if (isDark) NavinEditorialDividerDark else NavinEditorialDivider
    val accentGreen = if (isDark) NavinAiEmeraldLight else NavinAiEmerald
    val highlightNames = remember(matchedMembers, matchedBusinesses) {
        buildSet {
            matchedMembers.forEach { m ->
                if (m.fullName.trim().length >= 3) add(m.fullName.trim())
                if (m.gujaratiName.trim().length >= 3) add(m.gujaratiName.trim())
            }
            matchedBusinesses.forEach { b ->
                if (b.businessName.trim().length >= 3) add(b.businessName.trim())
                if (b.ownerName.trim().length >= 3) add(b.ownerName.trim())
            }
        }
    }

    @Suppress("DEPRECATION")
    val gujaratiSafePlatformStyle = remember { PlatformTextStyle(includeFontPadding = true) }

    SelectionContainer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            blocks.forEachIndexed { index, block ->
                when (block) {
                    is EditorialMarkdownBlock.Heading -> {
                        val topSpacer = if (index == 0) 0.dp else if (block.level <= 2) 10.dp else 7.dp
                        if (topSpacer > 0.dp) Spacer(Modifier.height(topSpacer))

                        val headingSize = when (block.level) {
                            1 -> 22.sp
                            2 -> 20.sp
                            3 -> 17.5.sp
                            else -> 15.5.sp
                        }
                        val headingLineHeight = when (block.level) {
                            1 -> 33.sp
                            2 -> 30.sp
                            3 -> 27.sp
                            else -> 25.sp
                        }
                        val headingColor = if (block.level == 3) h3Color else h2Color
                        val headingWeight = if (block.level <= 3) FontWeight.Bold else FontWeight.SemiBold

                        Text(
                            text = buildEditorialInlineText(
                                raw = block.text,
                                baseColor = headingColor,
                                boldColor = headingColor,
                                accentColor = accentGreen,
                                codeBgColor = if (isDark) NavinEditorialTableHeaderBgDark else NavinEditorialTableHeaderBg,
                                latinFontFamily = InterFontFamily,
                                preserveHeadingFont = true,
                                highlightNames = emptySet()
                            ),
                            style = TextStyle(
                                fontFamily = NavinEditorialHeadingFamily,
                                fontWeight = headingWeight,
                                fontSize = headingSize,
                                lineHeight = headingLineHeight,
                                letterSpacing = 0.2.sp,
                                platformStyle = gujaratiSafePlatformStyle
                            ),
                            color = headingColor,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    is EditorialMarkdownBlock.Divider -> {
                        HorizontalDivider(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            thickness = 1.dp,
                            color = dividerColor
                        )
                    }

                    is EditorialMarkdownBlock.BulletItem -> {
                        val clampedDepth = block.depth.coerceIn(0, 2)
                        val startIndent = (clampedDepth * 22).dp
                        val glyph = if (clampedDepth == 0) "•" else "○"
                        val glyphColor = if (clampedDepth == 0) h2Color else subBulletColor
                        val glyphSize = if (clampedDepth == 0) 17.sp else 14.sp

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = startIndent, top = if (clampedDepth == 0) 2.dp else 0.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = glyph,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = glyphSize,
                                    lineHeight = 26.5.sp,
                                    platformStyle = gujaratiSafePlatformStyle
                                ),
                                color = glyphColor,
                                modifier = Modifier.width(18.dp)
                            )
                            Text(
                                text = buildEditorialInlineText(
                                    raw = block.text,
                                    baseColor = bodyColor,
                                    boldColor = h2Color,
                                    accentColor = accentGreen,
                                    codeBgColor = if (isDark) NavinEditorialTableHeaderBgDark else NavinEditorialTableHeaderBg,
                                    latinFontFamily = InterFontFamily,
                                    preserveHeadingFont = false,
                                    highlightNames = highlightNames
                                ),
                                style = TextStyle(
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = if (clampedDepth == 0) 15.5.sp else 14.8.sp,
                                    lineHeight = if (clampedDepth == 0) 26.5.sp else 25.2.sp,
                                    letterSpacing = 0.25.sp,
                                    platformStyle = gujaratiSafePlatformStyle
                                ),
                                color = bodyColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is EditorialMarkdownBlock.NumberedItem -> {
                        val startIndent = (block.depth.coerceIn(0, 1) * 20).dp
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = startIndent, top = 2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = block.marker,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    lineHeight = 26.5.sp,
                                    platformStyle = gujaratiSafePlatformStyle
                                ),
                                color = accentGreen,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = buildEditorialInlineText(
                                    raw = block.text,
                                    baseColor = bodyColor,
                                    boldColor = h2Color,
                                    accentColor = accentGreen,
                                    codeBgColor = if (isDark) NavinEditorialTableHeaderBgDark else NavinEditorialTableHeaderBg,
                                    latinFontFamily = InterFontFamily,
                                    preserveHeadingFont = false,
                                    highlightNames = highlightNames
                                ),
                                style = TextStyle(
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 15.5.sp,
                                    lineHeight = 26.5.sp,
                                    letterSpacing = 0.25.sp,
                                    platformStyle = gujaratiSafePlatformStyle
                                ),
                                color = bodyColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is EditorialMarkdownBlock.Table -> {
                        Spacer(Modifier.height(2.dp))
                        EditorialMarkdownTable(
                            headers = block.headers,
                            rows = block.rows,
                            isDark = isDark,
                            bodyColor = bodyColor,
                            boldColor = h2Color,
                            accentColor = accentGreen,
                            highlightNames = highlightNames
                        )
                        Spacer(Modifier.height(2.dp))
                    }

                    is EditorialMarkdownBlock.Quote -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) NavinEditorialTableHeaderBgDark else NavinEditorialTableHeaderBg,
                            border = BorderStroke(
                                1.dp,
                                if (isDark) NavinEditorialTableBorderDark else NavinEditorialTableBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(accentGreen)
                                )
                                Text(
                                    text = buildEditorialInlineText(
                                        raw = block.text,
                                        baseColor = bodyColor,
                                        boldColor = h2Color,
                                        accentColor = accentGreen,
                                        codeBgColor = if (isDark) Color(0xFF1A251F) else NavinEditorialCream,
                                        latinFontFamily = InterFontFamily,
                                        preserveHeadingFont = false,
                                        highlightNames = highlightNames
                                    ),
                                    style = TextStyle(
                                        fontFamily = NotoSansGujaratiFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp,
                                        lineHeight = 25.5.sp,
                                        letterSpacing = 0.25.sp,
                                        platformStyle = gujaratiSafePlatformStyle
                                    ),
                                    color = bodyColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    is EditorialMarkdownBlock.Paragraph -> {
                        Text(
                            text = buildEditorialInlineText(
                                raw = block.text,
                                baseColor = bodyColor,
                                boldColor = h2Color,
                                accentColor = accentGreen,
                                codeBgColor = if (isDark) NavinEditorialTableHeaderBgDark else NavinEditorialTableHeaderBg,
                                latinFontFamily = InterFontFamily,
                                preserveHeadingFont = false,
                                highlightNames = highlightNames
                            ),
                            style = TextStyle(
                                fontFamily = NotoSansGujaratiFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.5.sp,
                                lineHeight = 26.5.sp,
                                letterSpacing = 0.25.sp,
                                platformStyle = gujaratiSafePlatformStyle
                            ),
                            color = bodyColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialMarkdownTable(
    headers: List<String>,
    rows: List<List<String>>,
    isDark: Boolean,
    bodyColor: Color,
    boldColor: Color,
    accentColor: Color,
    highlightNames: Set<String>
) {
    if (headers.isEmpty()) return
    val headerBg = if (isDark) NavinEditorialTableHeaderBgDark else NavinEditorialTableHeaderBg
    val borderColor = if (isDark) NavinEditorialTableBorderDark else NavinEditorialTableBorder
    val rowEvenBg = if (isDark) Color(0xFF16201B) else NavinEditorialCreamElevated
    val rowOddBg = if (isDark) Color(0xFF1A251F) else NavinEditorialCream

    // Compute balanced column widths so columns never crush Gujarati words and scroll smoothly horizontally
    val columnWidths: List<Dp> = remember(headers, rows) {
        headers.indices.map { col ->
            val headerLen = headers[col].replace("**", "").length
            val maxRowLen = rows.maxOfOrNull { row ->
                row.getOrElse(col) { "" }.replace("**", "").length
            } ?: 0
            val maxLen = maxOf(headerLen, maxRowLen)
            when {
                maxLen <= 10 -> 112.dp
                maxLen <= 18 -> 146.dp
                maxLen <= 28 -> 178.dp
                else -> 212.dp
            }
        }
    }

    @Suppress("DEPRECATION")
    val gujaratiSafePlatformStyle = remember { PlatformTextStyle(includeFontPadding = true) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = rowEvenBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Column {
                // Header Row (#EFECE4 warm beige background, bold headers)
                Row(
                    modifier = Modifier
                        .background(headerBg)
                        .height(IntrinsicSize.Min)
                ) {
                    headers.forEachIndexed { colIndex, headerText ->
                        if (colIndex > 0) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(borderColor)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(columnWidths[colIndex])
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = buildEditorialInlineText(
                                    raw = headerText,
                                    baseColor = boldColor,
                                    boldColor = boldColor,
                                    accentColor = accentColor,
                                    codeBgColor = rowOddBg,
                                    latinFontFamily = InterFontFamily,
                                    preserveHeadingFont = false,
                                    highlightNames = emptySet(),
                                    defaultWeight = FontWeight.Bold
                                ),
                                style = TextStyle(
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    lineHeight = 23.sp,
                                    letterSpacing = 0.2.sp,
                                    platformStyle = gujaratiSafePlatformStyle
                                ),
                                color = boldColor
                            )
                        }
                    }
                }

                // Data Rows with subtle alternating cream tint and thin #E2DFD7 dividers
                rows.forEachIndexed { rowIndex, row ->
                    HorizontalDivider(thickness = 1.dp, color = borderColor)
                    val rowBg = if (rowIndex % 2 == 0) rowEvenBg else rowOddBg
                    Row(
                        modifier = Modifier
                            .background(rowBg)
                            .height(IntrinsicSize.Min)
                    ) {
                        headers.indices.forEach { colIndex ->
                            if (colIndex > 0) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(borderColor)
                                )
                            }
                            val cellText = row.getOrElse(colIndex) { "" }
                            Box(
                                modifier = Modifier
                                    .width(columnWidths[colIndex])
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = buildEditorialInlineText(
                                        raw = cellText,
                                        baseColor = bodyColor,
                                        boldColor = boldColor,
                                        accentColor = accentColor,
                                        codeBgColor = headerBg,
                                        latinFontFamily = InterFontFamily,
                                        preserveHeadingFont = false,
                                        highlightNames = highlightNames
                                    ),
                                    style = TextStyle(
                                        fontFamily = NotoSansGujaratiFamily,
                                        fontWeight = if (colIndex == 0) FontWeight.Medium else FontWeight.Normal,
                                        fontSize = 14.sp,
                                        lineHeight = 23.8.sp,
                                        letterSpacing = 0.2.sp,
                                        platformStyle = gujaratiSafePlatformStyle
                                    ),
                                    color = bodyColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Parses inline Markdown (**bold**, *italic*, `code`) into an AnnotatedString while seamlessly
 * pairing Noto Sans Gujarati with Inter for English terms, parentheses, and numbers, and
 * highlighting phone numbers & matched Bagla Parivar member/business names.
 */
internal fun buildEditorialInlineText(
    raw: String,
    baseColor: Color,
    boldColor: Color,
    accentColor: Color,
    codeBgColor: Color,
    latinFontFamily: FontFamily,
    preserveHeadingFont: Boolean,
    highlightNames: Set<String>,
    defaultWeight: FontWeight = FontWeight.Normal
): AnnotatedString = buildAnnotatedString {
    val cleanBuilder = StringBuilder()
    val pendingSpans = mutableListOf<Triple<SpanStyle, Int, Int>>()

    var i = 0
    val len = raw.length
    while (i < len) {
        when {
            // Bold (**text**)
            raw.startsWith("**", i) -> {
                val close = raw.indexOf("**", i + 2)
                if (close > i + 2) {
                    val startOut = cleanBuilder.length
                    val inner = raw.substring(i + 2, close)
                    cleanBuilder.append(inner)
                    val endOut = cleanBuilder.length
                    pendingSpans.add(
                        Triple(
                            SpanStyle(fontWeight = FontWeight.Bold, color = boldColor),
                            startOut,
                            endOut
                        )
                    )
                    i = close + 2
                } else {
                    // Unclosed trailing ** during live streaming: skip raw asterisks gracefully
                    i += 2
                }
            }
            // Inline code (`code`)
            raw[i] == '`' -> {
                val close = raw.indexOf('`', i + 1)
                if (close > i + 1) {
                    val startOut = cleanBuilder.length
                    val inner = raw.substring(i + 1, close)
                    cleanBuilder.append(inner)
                    val endOut = cleanBuilder.length
                    pendingSpans.add(
                        Triple(
                            SpanStyle(
                                fontFamily = latinFontFamily,
                                fontWeight = FontWeight.Medium,
                                color = boldColor,
                                background = codeBgColor
                            ),
                            startOut,
                            endOut
                        )
                    )
                    i = close + 1
                } else {
                    i++
                }
            }
            // Italic (*text*) — avoid breaking multiplication or standalone asterisks
            raw[i] == '*' && i + 1 < len && raw[i + 1] != ' ' && raw[i + 1] != '*' -> {
                val close = raw.indexOf('*', i + 1)
                if (close > i + 1 && raw[close - 1] != ' ') {
                    val startOut = cleanBuilder.length
                    val inner = raw.substring(i + 1, close)
                    cleanBuilder.append(inner)
                    val endOut = cleanBuilder.length
                    pendingSpans.add(
                        Triple(
                            SpanStyle(fontStyle = FontStyle.Italic, color = baseColor),
                            startOut,
                            endOut
                        )
                    )
                    i = close + 1
                } else {
                    cleanBuilder.append(raw[i])
                    i++
                }
            }
            else -> {
                cleanBuilder.append(raw[i])
                i++
            }
        }
    }

    val rendered = cleanBuilder.toString()
    append(rendered)

    // 1. Pair Inter for Latin / English / numeric runs (unless preserving Noto Serif Gujarati headings)
    if (!preserveHeadingFont) {
        LATIN_NUMERIC_RUN_REGEX.findAll(rendered).forEach { match ->
            addStyle(
                SpanStyle(
                    fontFamily = latinFontFamily,
                    fontWeight = defaultWeight
                ),
                match.range.first,
                match.range.last + 1
            )
        }
    }

    // 2. Apply parsed Markdown bold / italic / code spans
    pendingSpans.forEach { (style, start, end) ->
        if (start in 0..rendered.length && end in start..rendered.length) {
            addStyle(style, start, end)
        }
    }

    // 3. Highlight phone numbers cleanly in bold forest green
    PHONE_HIGHLIGHT_REGEX.findAll(rendered).forEach { match ->
        val digitCount = match.value.count { it.isDigit() || it in '૦'..'૯' }
        if (digitCount >= 10) {
            addStyle(
                SpanStyle(
                    fontFamily = latinFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                ),
                match.range.first,
                match.range.last + 1
            )
        }
    }

    // 4. Highlight matched Bagla Parivar member & business names subtly in bold charcoal/green
    highlightNames.forEach { name ->
        var idx = rendered.indexOf(name, startIndex = 0, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                SpanStyle(fontWeight = FontWeight.Bold, color = boldColor),
                idx,
                idx + name.length
            )
            idx = rendered.indexOf(name, startIndex = idx + name.length, ignoreCase = true)
        }
    }
}
