package com.smartsave.contacts.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.smartsave.contacts.R
import com.smartsave.contacts.navigation.Screen

/** Real implementation, compiled only into the "full" edition. Emits its own
 * divider so excluding it does not leave a stray separator behind. */
@Composable
fun SheetsMenuEntry(onNavigate: (String) -> Unit) {
    MenuDivider()
    MenuRow(
        icon = Icons.Filled.TableChart,
        title = stringResource(R.string.home_row_sheets),
        subtitle = stringResource(R.string.home_row_sheets_desc),
        onClick = { onNavigate(Screen.SheetsSync.route) },
    )
}
