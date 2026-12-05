package com.smartlab.deshbujhi.feature.classroom

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.cssGradient
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ClassCode
import com.smartlab.deshbujhi.core.model.ClassStudent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The teal of everything that belongs to a class. */
internal val ClassTealTop = Color(0xFF2FC6B0)
internal val ClassTealBottom = Color(0xFF0F7A78)

/** The teal gradient behind the class hero cards, drawn at the angle of the design. */
internal fun Modifier.classGradient(degrees: Double): Modifier = drawWithCache {
    val brush = cssGradient(size, degrees, ClassTealTop, ClassTealBottom)
    onDrawBehind { drawRect(brush) }
}

/** What went wrong in a way every class screen can tell the player. */
enum class ClassProblem { OFFLINE, OTHER }

internal fun AppError.asClassProblem(): ClassProblem = if (this is AppError.Offline) ClassProblem.OFFLINE else ClassProblem.OTHER

@Composable
internal fun ClassProblem.text(): String = stringResource(
    if (this == ClassProblem.OFFLINE) R.string.class_problem_offline else R.string.class_problem_other,
)

/**
 * The six boxes of a class code. With [active] the box that is typed next
 * shows a caret, and empty boxes get the quiet border of an input.
 */
@Composable
internal fun CodeBoxes(code: String, modifier: Modifier = Modifier, active: Boolean = false) {
    val c = DeshTheme.colors
    // Six boxes of the design are a little wider than a narrow phone, so they share the width they get.
    Row(modifier.widthIn(max = 328.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(ClassCode.LENGTH) { index ->
            val letter = code.getOrNull(index)
            val isNext = active && index == code.length
            val shape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .background(c.surface, shape)
                    .border(2.dp, if (!active || isNext) c.primary else c.borderStrong, shape),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    letter != null -> Text(
                        letter.toString(),
                        style = DeshTheme.typography.headline,
                        color = if (active) c.textPrimary else c.textBrand,
                    )
                    isNext -> Box(Modifier.size(width = 2.dp, height = 28.dp).background(c.primary, Radius.full))
                }
            }
        }
    }
}

/** A row of a class list: an optional rank, the picture, the name, and a figure at the end. */
@Composable
internal fun StudentRow(
    student: ClassStudent,
    name: String,
    figure: String,
    figureColor: Color,
    modifier: Modifier = Modifier,
    rank: String? = null,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = DeshTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (highlighted) c.primarySoft else c.surface, shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (rank != null) {
            Text(
                rank,
                style = DeshTheme.typography.labelLarge,
                color = if (highlighted) c.textBrand else c.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(22.dp),
            )
        }
        Avatar(AvatarArt.of(student.avatar, student.userId), 36.dp)
        Text(
            name,
            style = DeshTheme.typography.labelLarge,
            color = c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(figure, style = DeshTheme.typography.labelMedium, color = figureColor)
    }
}

/** A question with two answers: the one that goes ahead, and the one that leaves things as they are. */
@Composable
internal fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = true,
) {
    val c = DeshTheme.colors
    DeshDialog(onDismiss = onDismiss) {
        Text(title, style = DeshTheme.typography.titleLarge, color = c.textPrimary, textAlign = TextAlign.Center)
        Text(body, style = DeshTheme.typography.bodyMedium, color = c.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        DeshButton(
            confirmLabel,
            onConfirm,
            Modifier.fillMaxWidth(),
            style = if (danger) DeshButtonStyle.Danger else DeshButtonStyle.Primary,
        )
        DeshButton(stringResource(R.string.class_cancel), onDismiss, style = DeshButtonStyle.Ghost, size = DeshButtonSize.Medium)
    }
}

/**
 * The last day of a class's work in words: "জমা শুক্রবার" within a week,
 * otherwise the date, and a plain note once the day is over.
 */
@Composable
internal fun dueText(dueOn: LocalDate, today: LocalDate = LocalDate.now()): String {
    val locale = if (isEnglish()) Locale.ENGLISH else Locale.forLanguageTag("bn")
    val days = ChronoUnit.DAYS.between(today, dueOn)
    return when {
        days < 0 -> stringResource(R.string.class_due_over)
        days == 0L -> stringResource(R.string.class_due_today)
        days < DAYS_NAMED -> stringResource(R.string.class_due, dueOn.dayOfWeek.getDisplayName(TextStyle.FULL, locale))
        else -> stringResource(R.string.class_due, localDigits(dueOn.format(DateTimeFormatter.ofPattern("d MMMM", locale))))
    }
}

/** A day less than a week away is named by its weekday, which cannot be mistaken then. */
private const val DAYS_NAMED = 7
