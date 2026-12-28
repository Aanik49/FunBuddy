package com.funbuddy.app.ui.maker

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.ui.Mascot
import com.funbuddy.app.ui.Pose
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.glossy
import com.funbuddy.app.ui.popIn

/** Big card that starts something new. Buddy holds up what it is about. */
@Composable
internal fun StartCard(@StringRes title: Int, @StringRes body: Int, color: Color, buddy: Pose, order: Int, high: Dp = 158.dp, onClick: () -> Unit) {
    val deep = lerp(color, Color.Black, 0.15f)
    Box(
        Modifier.popIn(order).bouncyClick(onClick).fillMaxWidth().heightIn(min = high).glossy(color),
    ) {
        Mascot(Modifier.align(Alignment.BottomEnd).offset((-4).dp, 20.dp).width(166.dp).clearAndSetSemantics { }, buddy)
        Column(Modifier.align(Alignment.CenterStart).padding(start = 22.dp, end = 176.dp, top = 16.dp, bottom = 16.dp), Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(stringResource(body), style = MaterialTheme.typography.bodyLarge, color = Color.White)
            Icon(
                painterResource(R.drawable.ic_plus), null,
                Modifier.padding(top = 10.dp).size(38.dp).background(Color.White, CircleShape).padding(8.dp), tint = deep,
            )
        }
    }
}
