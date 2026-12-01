package ua.kpi.iot_lighting.prac6.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/**
 * Числовий показник із плавним переходом до нового значення (ПЗ21).
 *
 * Сенсори оновлюються кілька разів на секунду, тому анімація не
 * перезапускається на кожному кадрі, а лише підтягує число до цілі.
 * Це прибирає смикання цифр у картках моніторингу.
 */
@Composable
fun AnimatedNumber(
    value: Float,
    format: (Float) -> String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val animated by animateFloatAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "animatedNumber",
    )
    Text(
        text = format(animated),
        style = style,
        color = color,
        modifier = modifier,
    )
}

/**
 * Текстовий показник із коротким слайдом при зміні (ПЗ21).
 *
 * Для рідкісних подій: рівень батареї, температура, статус. Часті
 * оновлення сенсорів сюди не потрапляють, інакше текст мерехтів би.
 */
@Composable
fun AnimatedValueText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically { height -> height / 3 } + fadeIn(tween(180))) togetherWith
                (slideOutVertically { height -> -height / 3 } + fadeOut(tween(120)))
        },
        label = "animatedText",
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            modifier = modifier,
        )
    }
}
