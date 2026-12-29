package com.zevra.planner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Activity
import com.zevra.planner.model.PlannerData
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.ago
import java.time.LocalDateTime

/** Who did what, newest first, joined by a thin line. */
@Composable
fun ActivityList(data: PlannerData, items: List<Activity>, modifier: Modifier = Modifier) {
    val now = LocalDateTime.now()
    val line = scheme.outlineVariant
    Column(modifier) {
        items.forEachIndexed { i, a ->
            val person = data.person(a.personId) ?: return@forEachIndexed
            key(a.id) {
                Row(
                    Modifier.fillMaxWidth().drawBehind { if (i < items.lastIndex) drawLine(line, Offset(20.dp.toPx(), 48.dp.toPx()), Offset(20.dp.toPx(), size.height), 1.5.dp.toPx()) }.padding(vertical = 8.dp),
                    Arrangement.spacedBy(14.dp),
                ) {
                    Avatar(person.name, person.look, size = 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(if (person.id == data.me.id) "You" else person.firstName) }; append(" ${a.text}") }, style = type.bodyLarge)
                        Quiet(listOfNotNull(data.event(a.eventId)?.name, ago(a.at, now)).joinToString(", "))
                    }
                }
            }
        }
    }
}
