package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.islamic.LocalDuaSpeaker
import com.example.islamic.MistakeTip
import com.example.islamic.NamazGuideContent
import com.example.islamic.PrayerStep
import com.example.islamic.RakatRow
import com.example.islamic.Recitation
import com.example.ui.components.CompanionCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CompanionTheme

private enum class GuidePart(val en: String, val bn: String, val icon: ImageVector) {
    STEPS("How to pray", "নামাজের নিয়ম", Icons.Filled.SelfImprovement),
    RAKATS("Rakats", "রাকাত", Icons.Filled.TableChart),
    WUDU("Wudu", "ওযু", Icons.Filled.WaterDrop),
    RECITATIONS("What to say", "যা পড়বেন", Icons.AutoMirrored.Filled.MenuBook),
    MISTAKES("Mistakes", "ভুলগুলো", Icons.Filled.ReportProblem)
}

private fun bnDigits(n: Int): String {
    val d = "০১২৩৪৫৬৭৮৯"
    return n.toString().map { if (it.isDigit()) d[it - '0'] else it }.joinToString("")
}

private fun num(n: Int, bangla: Boolean) = if (bangla) bnDigits(n) else n.toString()

/**
 * Namaz guide for the Deen tab: how to pray step by step (with what to say in each step),
 * a rakat table, wudu, every recitation with Bangla pronunciation, and common mistakes.
 */
@Composable
fun NamazGuideSection(isBangla: Boolean) {
    val c = CompanionTheme.colors
    var partKey by rememberSaveable { mutableStateOf(GuidePart.STEPS.name) }
    val part = GuidePart.valueOf(partKey)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GuidePart.entries.forEach { p ->
                val active = p == part
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) c.primary else c.cardBg)
                        .border(1.dp, if (active) c.primary else c.borderSubtle, RoundedCornerShape(50))
                        .clickable { partKey = p.name }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag("namaz_part_${p.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(p.icon, contentDescription = null, tint = if (active) c.onPrimary else c.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBangla) p.bn else p.en,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) c.onPrimary else c.textPrimary
                    )
                }
            }
        }

        when (part) {
            GuidePart.STEPS -> StepsPart(isBangla)
            GuidePart.RAKATS -> RakatsPart(isBangla)
            GuidePart.WUDU -> WuduPart(isBangla)
            GuidePart.RECITATIONS -> RecitationsPart(isBangla)
            GuidePart.MISTAKES -> MistakesPart(isBangla)
        }
    }
}

@Composable
private fun GuideHeader(title: String, subtitle: String) {
    val c = CompanionTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(c.cardRadius))
            .background(c.heroBrush)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.heroText)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.heroSub)
        }
    }
}

// ---------------------------------------------------------------- How to pray

@Composable
private fun StepsPart(isBangla: Boolean) {
    GuideHeader(
        title = if (isBangla) "নামাজ পড়ার নিয়ম, ধাপে ধাপে" else "How to pray, step by step",
        subtitle = if (isBangla) "প্রতিটি ধাপে কী করবেন আর কী পড়বেন। শুনতে ▶ চাপুন।"
        else "What to do and what to say in each step. Tap ▶ to listen."
    )
    val steps = NamazGuideContent.prayerSteps
    Column {
        steps.forEachIndexed { index, step ->
            StepRow(step = step, isBangla = isBangla, isLast = index == steps.lastIndex)
        }
    }
}

@Composable
private fun StepRow(step: PrayerStep, isBangla: Boolean, isLast: Boolean) {
    val c = CompanionTheme.colors
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(
            modifier = Modifier.width(40.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(32.dp).clip(CircleShape).background(c.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(num(step.number, isBangla), color = c.onPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .background(c.primary.copy(alpha = 0.25f))
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        CompanionCard(
            modifier = Modifier.weight(1f).padding(bottom = 12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
        ) {
            Text(
                text = if (isBangla) step.titleBn else step.titleEn,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isBangla) step.doBn else step.doEn,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )
            step.recitationIds.mapNotNull { NamazGuideContent.recitation(it) }.forEach { rec ->
                Spacer(Modifier.height(10.dp))
                RecitationBlock(rec = rec, isBangla = isBangla, startExpanded = rec.arabic.length < 70)
            }
        }
    }
}

// ---------------------------------------------------------------- Recitation block (used by steps and list)

@Composable
fun RecitationBlock(rec: Recitation, isBangla: Boolean, startExpanded: Boolean = true) {
    val c = CompanionTheme.colors
    val speaker = LocalDuaSpeaker.current
    val playing = speaker?.playingId?.value == rec.id
    var expanded by rememberSaveable(rec.id) { mutableStateOf(startExpanded) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.primarySoft.copy(alpha = if (c.isDark) 0.6f else 0.55f))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f).clickable { expanded = !expanded }
            ) {
                Text(
                    text = if (isBangla) rec.nameBn else rec.nameEn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = c.primary
                )
                val times = if (isBangla) rec.timesBn else rec.timesEn
                if (times.isNotBlank()) {
                    Text(times, style = MaterialTheme.typography.labelSmall, color = c.accentGold, fontWeight = FontWeight.SemiBold)
                }
            }
            if (speaker != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.primary)
                        .clickable {
                            speaker.toggle(
                                rec.id, rec.arabic, rec.banglaPronunciation, rec.englishPronunciation,
                                rec.meaningBn, rec.meaningEn, isBangla
                            )
                        }
                        .testTag("play_${rec.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (playing) "Stop" else "Listen",
                        tint = c.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Hide" else "Show",
                tint = c.textSecondary,
                modifier = Modifier.size(28.dp).clip(CircleShape).clickable { expanded = !expanded }.padding(2.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = rec.arabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = 23.sp,
                    lineHeight = 38.sp,
                    color = c.textPrimary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                LabeledLine(label = "উচ্চারণ", text = rec.banglaPronunciation, strong = true)
                if (!isBangla) {
                    LabeledLine(label = "Say", text = rec.englishPronunciation, strong = false)
                }
                LabeledLine(
                    label = if (isBangla) "অর্থ" else "Meaning",
                    text = if (isBangla) rec.meaningBn else rec.meaningEn,
                    strong = false
                )
            }
        }
    }
}

@Composable
private fun LabeledLine(label: String, text: String, strong: Boolean) {
    val c = CompanionTheme.colors
    Row(modifier = Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(c.cardBg)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
            color = if (strong) c.textPrimary else c.textSecondary
        )
    }
}

// ---------------------------------------------------------------- Rakats

@Composable
private fun RakatsPart(isBangla: Boolean) {
    val c = CompanionTheme.colors
    GuideHeader(
        title = if (isBangla) "পাঁচ ওয়াক্ত নামাজের রাকাত" else "Rakats of the five prayers",
        subtitle = if (isBangla) "হানাফি মাযহাব অনুযায়ী, ক্রম অনুসারে বাম থেকে ডানে।"
        else "Hanafi order, read from left to right."
    )
    CompanionCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        val headers = if (isBangla) listOf("সুন্নত", "ফরজ", "সুন্নত", "বিতর", "নফল", "মোট")
        else listOf("Sunnah", "Fard", "Sunnah", "Witr", "Nafl", "Total")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (isBangla) "নামাজ" else "Prayer",
                modifier = Modifier.weight(1.4f),
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                fontWeight = FontWeight.Bold
            )
            headers.forEach { h ->
                Text(
                    h,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        NamazGuideContent.rakats.forEachIndexed { i, row ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.borderSubtle))
            RakatTableRow(row, isBangla)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Legend(color = c.primary, filled = true, text = if (isBangla) "ফরজ" else "Fard")
            Legend(color = c.primary, filled = false, text = if (isBangla) "সুন্নত" else "Sunnah")
            Legend(color = c.textSecondary, filled = false, dashed = true, text = if (isBangla) "ঐচ্ছিক" else "Optional")
        }
    }
}

@Composable
private fun RakatTableRow(row: RakatRow, isBangla: Boolean) {
    val c = CompanionTheme.colors
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (isBangla) row.nameBn else row.nameEn,
                modifier = Modifier.weight(1.4f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary
            )
            RakatPill(row.sunnahBefore, isBangla, kind = if (row.sunnahBeforeOptional) PillKind.OPTIONAL else PillKind.SUNNAH)
            RakatPill(row.fard, isBangla, kind = PillKind.FARD)
            RakatPill(row.sunnahAfter, isBangla, kind = PillKind.SUNNAH)
            RakatPill(row.witr, isBangla, kind = PillKind.WITR)
            RakatPill(row.nafl, isBangla, kind = PillKind.OPTIONAL)
            Text(
                num(row.total, isBangla),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary
            )
        }
        val note = if (isBangla) row.noteBn else row.noteEn
        if (note.isNotBlank()) {
            Text(note, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
        }
    }
}

private enum class PillKind { FARD, SUNNAH, WITR, OPTIONAL }

@Composable
private fun RowScope.RakatPill(count: Int, isBangla: Boolean, kind: PillKind) {
    val c = CompanionTheme.colors
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        if (count == 0) {
            Text("–", color = c.textSecondary.copy(alpha = 0.5f), style = MaterialTheme.typography.bodyMedium)
        } else {
            val shape = RoundedCornerShape(10.dp)
            val (bg, fg, border) = when (kind) {
                PillKind.FARD -> Triple(c.primary, c.onPrimary, c.primary)
                PillKind.SUNNAH -> Triple(c.primarySoft, c.primary, c.primary.copy(alpha = 0.35f))
                PillKind.WITR -> Triple(c.accentGoldMuted, c.accentGold, c.accentGold.copy(alpha = 0.4f))
                PillKind.OPTIONAL -> Triple(Color.Transparent, c.textSecondary, c.borderSubtle)
            }
            Box(
                modifier = Modifier
                    .size(width = 34.dp, height = 28.dp)
                    .clip(shape)
                    .background(bg)
                    .border(1.dp, border, shape),
                contentAlignment = Alignment.Center
            ) {
                Text(num(count, isBangla), color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun Legend(color: Color, filled: Boolean, text: String, dashed: Boolean = false) {
    val c = CompanionTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (filled) color else if (dashed) Color.Transparent else c.primarySoft)
                .border(1.dp, if (dashed) c.borderSubtle else color.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
    }
}

// ---------------------------------------------------------------- Wudu

@Composable
private fun WuduPart(isBangla: Boolean) {
    val c = CompanionTheme.colors
    val steps = NamazGuideContent.wuduSteps
    GuideHeader(
        title = if (isBangla) "ওযু করার নিয়ম" else "How to make wudu",
        subtitle = if (isBangla) "${bnDigits(steps.size)}টি ধাপ, এর মধ্যে ${bnDigits(steps.count { it.fard })}টি ফরজ।"
        else "${steps.size} steps, ${steps.count { it.fard }} of them are Fard."
    )
    CompanionCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        steps.forEachIndexed { i, step ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (step.fard) c.primary else c.primarySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        num(i + 1, isBangla),
                        color = if (step.fard) c.onPrimary else c.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBangla) step.textBn else step.textEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary
                    )
                    if (step.fard) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (isBangla) "ফরজ" else "FARD",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = c.accentGold
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Recitations list

@Composable
private fun RecitationsPart(isBangla: Boolean) {
    GuideHeader(
        title = if (isBangla) "নামাজে যা পড়বেন" else "What to say in prayer",
        subtitle = if (isBangla) "আরবি, বাংলা উচ্চারণ ও অর্থ। শুনতে ▶ চাপুন।"
        else "Arabic, Bangla pronunciation and meaning. Tap ▶ to listen."
    )
    NamazGuideContent.recitations.forEach { rec ->
        RecitationBlock(rec = rec, isBangla = isBangla, startExpanded = rec.arabic.length < 70)
    }
}

// ---------------------------------------------------------------- Mistakes

@Composable
private fun MistakesPart(isBangla: Boolean) {
    GuideHeader(
        title = if (isBangla) "সাধারণ ভুল ও সঠিক নিয়ম" else "Common mistakes and the right way",
        subtitle = if (isBangla) "এগুলো ঠিক করলে নামাজ আরও সুন্দর হয়।" else "Small fixes that make your prayer better."
    )
    NamazGuideContent.mistakes.forEach { MistakeCard(it, isBangla) }
}

@Composable
private fun MistakeCard(tip: MistakeTip, isBangla: Boolean) {
    val c = CompanionTheme.colors
    CompanionCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier.size(24.dp).clip(CircleShape).background(c.dangerMuted),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Close, contentDescription = null, tint = c.danger, modifier = Modifier.size(15.dp)) }
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (isBangla) tip.wrongBn else tip.wrongEn,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier.size(24.dp).clip(CircleShape).background(c.successMuted),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(15.dp)) }
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (isBangla) tip.rightBn else tip.rightEn,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.success,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
