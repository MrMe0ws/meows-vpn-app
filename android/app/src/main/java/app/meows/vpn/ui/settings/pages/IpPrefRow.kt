package app.meows.vpn.ui.settings.pages

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.meows.vpn.MeowsViewModel
import app.meows.vpn.XKStore
import app.meows.vpn.i18n.tr
import app.meows.vpn.ui.settings.ChoiceDialog
import app.meows.vpn.ui.settings.ValueRow

/** «Предпочитаемый тип IP» (IPv4 / IPv6 / Авто): выбор в диалоге, применяется переподключением. */
@Composable
fun IpPrefRow(vm: MeowsViewModel) {
    var open by remember { mutableStateOf(false) }
    val keys = listOf("v4", "v6", "auto")
    val names = listOf("IPv4", "IPv6", tr("Авто"))
    val cur = keys.indexOf(vm.strPref(XKStore.P_IP_PREF, "v4")).coerceAtLeast(0)
    val title = tr("Предпочитаемый тип IP")
    ValueRow(Icons.Rounded.Dns, title, names[cur], onClick = { open = true })
    if (open) ChoiceDialog(title, names, cur, onDismiss = { open = false }) {
        vm.setStrPref(XKStore.P_IP_PREF, keys[it], reconnect = true); open = false
    }
}
