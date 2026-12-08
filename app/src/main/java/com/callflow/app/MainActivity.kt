package com.callflow.app

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.callflow.app.ui.CallFlowApp
import com.callflow.app.ui.CallFlowViewModel
import com.callflow.app.ui.theme.CallFlowTheme

class MainActivity : ComponentActivity() {
    private var vmRef: CallFlowViewModel? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { vmRef?.refreshSims() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: CallFlowViewModel = viewModel()
            vmRef = vm
            val darkTheme = when (vm.darkMode) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }
            CallFlowTheme(darkTheme = darkTheme, dynamicColor = vm.dynamicColor) {
                CallFlowApp(vm)
            }
        }
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.READ_PHONE_NUMBERS,
                Manifest.permission.CALL_PHONE,
            )
        )
    }

    override fun onResume() {
        super.onResume()
        vmRef?.refreshSims()
    }
}
