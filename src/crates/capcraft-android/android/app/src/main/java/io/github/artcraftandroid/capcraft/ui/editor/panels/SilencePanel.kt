package io.github.artcraftandroid.capcraft.ui.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import io.github.artcraftandroid.capcraft.ui.i18n.tr

/** Remove silence: quiet stretches on the main track cut out directly, no transcript needed. */
@Composable
fun SilencePanel(vm: EditorViewModel) {
    PanelFrame("Remove silence", vm, titleOnTop = true) {
        Spacer(Modifier.height(16.dp))
        Text(
            tr("Cuts quiet stretches out of the main track. One Undo brings them back."),
            style = Type.Small.copy(color = Palette.TextSecondary, fontSize = 13.sp),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            listOf(300_000L to "0.3s", 500_000L to "0.5s", 1_000_000L to "1s").forEachIndexed { i, (us, label) ->
                if (i > 0) Spacer(Modifier.weight(0.2f))
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Palette.Card)
                        .clickable { vm.removeSilence(us) }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = Type.Body.copy(color = Palette.DockText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            tr("Shorter cuts more pauses; longer only cuts long silences."),
            style = Type.Small.copy(color = Palette.TextSecondary, fontSize = 12.sp),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}
