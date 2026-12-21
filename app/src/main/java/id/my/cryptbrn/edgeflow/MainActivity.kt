package id.my.cryptbrn.edgeflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import id.my.cryptbrn.edgeflow.ui.navigation.EdgeFlowApp
import id.my.cryptbrn.edgeflow.ui.theme.EdgeFlowTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EdgeFlowTheme {
                EdgeFlowApp()
            }
        }
    }
}
