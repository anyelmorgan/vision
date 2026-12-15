package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OpticalBlue
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.utils.DateUtils
import java.util.Calendar
import java.util.TimeZone

@Composable
fun OptiVisionLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val cdLogo = stringResource(R.string.cd_logo)
    val circleSize = if (compact) 34.dp else 44.dp
    val titleFontSize = if (compact) 23.sp else 29.sp
    val sloganFontSize = if (compact) 11.sp else 13.sp

    Column(
        modifier = modifier.semantics { contentDescription = cdLogo },
        horizontalAlignment = Alignment.Start,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(modifier = Modifier.size(circleSize)) {
                val w = size.width
                val h = size.height
                val center = Offset(w * 0.54f, h * 0.54f)
                val ringRadius = w * 0.34f

                // Outer top-left concentric arc matching the Opti Visión 'O'
                val arcRadius = w * 0.46f
                drawArc(
                    color = NavyPrimary,
                    startAngle = 165f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = w * 0.085f, cap = StrokeCap.Round),
                )

                // Bold navy circle ring ('O')
                drawCircle(
                    color = NavyPrimary,
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = w * 0.12f),
                )

                // Almond eye outline inside the 'O'
                val eyePath = Path().apply {
                    val left = center.x - ringRadius * 0.62f
                    val right = center.x + ringRadius * 0.62f
                    val topY = center.y - ringRadius * 0.48f
                    val botY = center.y + ringRadius * 0.48f
                    moveTo(left, center.y)
                    quadraticTo(center.x, topY, right, center.y)
                    quadraticTo(center.x, botY, left, center.y)
                    close()
                }
                drawPath(
                    path = eyePath,
                    color = TextPrimary,
                    style = Stroke(width = w * 0.042f),
                )

                // Iris & light glint
                drawCircle(
                    color = TextPrimary,
                    radius = ringRadius * 0.28f,
                    center = center,
                )
                drawCircle(
                    color = Color.White,
                    radius = ringRadius * 0.09f,
                    center = Offset(center.x + ringRadius * 0.10f, center.y - ringRadius * 0.10f),
                )
            }

            Spacer(modifier = Modifier.width(3.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = titleFontSize,
                        )
                    ) {
                        append("pti ")
                    }
                    withStyle(
                        SpanStyle(
                            color = NavyPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = titleFontSize,
                        )
                    ) {
                        append("V")
                    }
                    withStyle(
                        SpanStyle(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = titleFontSize,
                        )
                    ) {
                        append("isión")
                    }
                },
                letterSpacing = (-0.5).sp,
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.app_slogan),
            color = TextSecondary,
            fontSize = sloganFontSize,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = OutlineSubtle,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    dateMillis: Long,
    enabled: Boolean,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = DateUtils.formatDate(dateMillis),
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            enabled = enabled,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = label,
                    tint = if (enabled) OpticalBlue else TextSecondary,
                )
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        if (enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { showDialog = true },
            )
        }
    }

    if (showDialog) {
        val initialUtcMillis = remember(dateMillis) { localMillisToUtcPickerMillis(dateMillis) }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedUtc = datePickerState.selectedDateMillis
                        if (selectedUtc != null) {
                            onDateSelected(utcPickerMillisToLocalNoonMillis(selectedUtc))
                        }
                        showDialog = false
                    },
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun localMillisToUtcPickerMillis(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0,
        )
    }
    return utcCal.timeInMillis
}

private fun utcPickerMillisToLocalNoonMillis(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val localCal = Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            12,
            0,
            0,
        )
    }
    return localCal.timeInMillis
}
