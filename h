warning: in the working copy of 'app/src/main/java/com/sentinel/recaudacion/MainActivity.kt', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'app/src/main/java/com/sentinel/recaudacion/ui/home/HomeScreen.kt', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'app/src/main/java/com/sentinel/recaudacion/ui/navigation/Destinations.kt', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'app/src/main/java/com/sentinel/recaudacion/ui/navigation/SentinelNavHost.kt', LF will be replaced by CRLF the next time Git touches it
[1mdiff --git a/app/src/main/java/com/sentinel/recaudacion/MainActivity.kt b/app/src/main/java/com/sentinel/recaudacion/MainActivity.kt[m
[1mindex 4e108a2..ed94446 100644[m
[1m--- a/app/src/main/java/com/sentinel/recaudacion/MainActivity.kt[m
[1m+++ b/app/src/main/java/com/sentinel/recaudacion/MainActivity.kt[m
[36m@@ -7,7 +7,14 @@[m [mimport androidx.activity.enableEdgeToEdge[m
 import androidx.compose.foundation.layout.fillMaxSize[m
 import androidx.compose.material3.MaterialTheme[m
 import androidx.compose.material3.Surface[m
[32m+[m[32mimport androidx.compose.runtime.getValue[m
[32m+[m[32mimport androidx.compose.runtime.mutableStateOf[m
[32m+[m[32mimport androidx.compose.runtime.remember[m
[32m+[m[32mimport androidx.compose.runtime.setValue[m
 import androidx.compose.ui.Modifier[m
[32m+[m[32mimport com.sentinel.recaudacion.data.settings.ConsentStore[m
[32m+[m[32mimport com.sentinel.recaudacion.data.settings.DeviceIdentityStore[m
[32m+[m[32mimport com.sentinel.recaudacion.ui.consent.MonitoringPolicyScreen[m
 import com.sentinel.recaudacion.ui.navigation.SentinelNavHost[m
 import com.sentinel.recaudacion.ui.theme.SentinelTheme[m
 [m
[36m@@ -15,15 +22,34 @@[m [mclass MainActivity : ComponentActivity() {[m
     override fun onCreate(savedInstanceState: Bundle?) {[m
         enableEdgeToEdge()[m
         super.onCreate(savedInstanceState)[m
[32m+[m
[32m+[m[32m        // El consentimiento se resuelve antes de montar la navegación: sin aceptar no hay[m
[32m+[m[32m        // pantalla de inicio, ni accesos directos a secciones.[m
[32m+[m[32m        val consent = ConsentStore(this)[m
[32m+[m[32m        val identity = DeviceIdentityStore(this)[m
[32m+[m
         setContent {[m
             SentinelTheme {[m
                 Surface([m
                     modifier = Modifier.fillMaxSize(),[m
                     color = MaterialTheme.colorScheme.background,[m
                 ) {[m
[31m-                    SentinelNavHost()[m
[32m+[m[32m                    var accepted by remember { mutableStateOf(consent.isAccepted()) }[m
[32m+[m
[32m+[m[32m                    if (accepted) {[m
[32m+[m[32m                        SentinelNavHost()[m
[32m+[m[32m                    } else {[m
[32m+[m[32m                        MonitoringPolicyScreen([m
[32m+[m[32m                            onboarding = true,[m
[32m+[m[32m                            onAccept = {[m
[32m+[m[32m                                consent.accept(identity.id)[m
[32m+[m[32m                                accepted = true[m
[32m+[m[32m                            },[m
[32m+[m[32m                            onBack = {},[m
[32m+[m[32m                        )[m
[32m+[m[32m                    }[m
                 }[m
             }[m
         }[m
     }[m
[31m-}[m
[32m+[m[32m}[m
\ No newline at end of file[m
[1mdiff --git a/app/src/main/java/com/sentinel/recaudacion/ui/consent/MonitoringPolicyScreen.kt b/app/src/main/java/com/sentinel/recaudacion/ui/consent/MonitoringPolicyScreen.kt[m
[1mindex c062f3c..8c005e9 100644[m
[1m--- a/app/src/main/java/com/sentinel/recaudacion/ui/consent/MonitoringPolicyScreen.kt[m
[1m+++ b/app/src/main/java/com/sentinel/recaudacion/ui/consent/MonitoringPolicyScreen.kt[m
[36m@@ -13,13 +13,21 @@[m [mimport androidx.compose.material3.MaterialTheme[m
 import androidx.compose.material3.OutlinedButton[m
 import androidx.compose.material3.Text[m
 import androidx.compose.runtime.Composable[m
[32m+[m[32mimport androidx.compose.runtime.remember[m
 import androidx.compose.ui.Modifier[m
[32m+[m[32mimport androidx.compose.ui.platform.LocalContext[m
 import androidx.compose.ui.unit.dp[m
[32m+[m[32mimport com.sentinel.recaudacion.data.settings.ConsentStore[m
[32m+[m[32mimport com.sentinel.recaudacion.data.settings.DeviceIdentityStore[m
 import com.sentinel.recaudacion.detection.MonitoringPolicy[m
[32m+[m[32mimport java.text.SimpleDateFormat[m
[32m+[m[32mimport java.util.Date[m
[32m+[m[32mimport java.util.Locale[m
 [m
 /**[m
  * Política de monitoreo. En modo [onboarding] se muestra antes de usar la app y pide aceptación[m
[31m- * explícita; en modo consulta se abre desde Inicio y solo se lee.[m
[32m+[m[32m * explícita; en modo consulta se abre desde Inicio y solo se lee, mostrando el registro de[m
[32m+[m[32m * aceptación que quedó en este teléfono.[m
  */[m
 @Composable[m
 fun MonitoringPolicyScreen([m
[36m@@ -59,9 +67,32 @@[m [mfun MonitoringPolicyScreen([m
                 Text("Acepto y continúo")[m
             }[m
         } else {[m
[32m+[m[32m            ConsentRecord()[m
             OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {[m
                 Text("Volver")[m
             }[m
         }[m
     }[m
[32m+[m[32m}[m
[32m+[m
[32m+[m[32m/** Registro de aceptación de este teléfono: qué versión, cuándo y en qué dispositivo. */[m
[32m+[m[32m@Composable[m
[32m+[m[32mprivate fun ConsentRecord() {[m
[32m+[m[32m    val context = LocalContext.current[m
[32m+[m[32m    val texto = remember {[m
[32m+[m[32m        val consent = ConsentStore(context)[m
[32m+[m[32m        if (!consent.isAccepted()) {[m
[32m+[m[32m            "Sin aceptar en este teléfono."[m
[32m+[m[32m        } else {[m
[32m+[m[32m            val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())[m
[32m+[m[32m                .format(Date(consent.acceptedAt))[m
[32m+[m[32m            val equipo = DeviceIdentityStore(context).friendlyName[m
[32m+[m[32m            "Aceptada en este teléfono: versión ${consent.acceptedVersion} · $fecha · $equipo"[m
[32m+[m[32m        }[m
[32m+[m[32m    }[m
[32m+[m[32m    Text([m
[32m+[m[32m        texto,[m
[32m+[m[32m        style = MaterialTheme.typography.bodySmall,[m
[32m+[m[32m        modifier = Modifier.padding(vertical = 10.dp),[m
[32m+[m[32m    )[m
 }[m
\ No newline at end of file[m
[1mdiff --git a/app/src/main/java/com/sentinel/recaudacion/ui/home/HomeScreen.kt b/app/src/main/java/com/sentinel/recaudacion/ui/home/HomeScreen.kt[m
[1mindex 6dfc152..709daf3 100644[m
[1m--- a/app/src/main/java/com/sentinel/recaudacion/ui/home/HomeScreen.kt[m
[1m+++ b/app/src/main/java/com/sentinel/recaudacion/ui/home/HomeScreen.kt[m
[36m@@ -125,6 +125,9 @@[m [mfun HomeScreen([m
             SectionItem(Icons.Filled.Shield, "Detección en billeteras", "Accesibilidad opt-in · solo aviso (experimental)") {[m
                 onOpen(Routes.ACCESSIBILITY)[m
             }[m
[32m+[m[32m            SectionItem(Icons.Filled.Shield, "Política de monitoreo", "Qué se lee, qué se envía y registro de aceptación") {[m
[32m+[m[32m                onOpen(Routes.POLICY)[m
[32m+[m[32m            }[m
             SectionItem(Icons.Outlined.History, "Historial", "Incidentes registrados") {[m
                 onOpen(Routes.HISTORY)[m
             }[m
[1mdiff --git a/app/src/main/java/com/sentinel/recaudacion/ui/navigation/Destinations.kt b/app/src/main/java/com/sentinel/recaudacion/ui/navigation/Destinations.kt[m
[1mindex 4924ff9..4af93e8 100644[m
[1m--- a/app/src/main/java/com/sentinel/recaudacion/ui/navigation/Destinations.kt[m
[1m+++ b/app/src/main/java/com/sentinel/recaudacion/ui/navigation/Destinations.kt[m
[36m@@ -11,5 +11,6 @@[m [mobject Routes {[m
     const val HISTORY = "history"[m
     const val DIAGNOSTICS = "diagnostics"[m
     const val ACCESSIBILITY = "accessibility"[m
[32m+[m[32m    const val POLICY = "policy"[m
 [m
[31m-}[m
[32m+[m[32m}[m
\ No newline at end of file[m
[1mdiff --git a/app/src/main/java/com/sentinel/recaudacion/ui/navigation/SentinelNavHost.kt b/app/src/main/java/com/sentinel/recaudacion/ui/navigation/SentinelNavHost.kt[m
[1mindex d40b430..4ef9e42 100644[m
[1m--- a/app/src/main/java/com/sentinel/recaudacion/ui/navigation/SentinelNavHost.kt[m
[1m+++ b/app/src/main/java/com/sentinel/recaudacion/ui/navigation/SentinelNavHost.kt[m
[36m@@ -7,6 +7,7 @@[m [mimport androidx.navigation.compose.rememberNavController[m
 import com.sentinel.recaudacion.ui.alarm.AlarmTestScreen[m
 import com.sentinel.recaudacion.ui.alarm.SimulatedTextTestScreen[m
 import com.sentinel.recaudacion.ui.blacklist.BlacklistScreen[m
[32m+[m[32mimport com.sentinel.recaudacion.ui.consent.MonitoringPolicyScreen[m
 import com.sentinel.recaudacion.ui.diagnostics.ScreenScanViewerScreen[m
 import com.sentinel.recaudacion.ui.history.HistoryScreen[m
 import com.sentinel.recaudacion.ui.home.HomeScreen[m
[36m@@ -55,5 +56,12 @@[m [mfun SentinelNavHost() {[m
         composable(Routes.DIAGNOSTICS) {[m
             ScreenScanViewerScreen(onBack = { nav.popBackStack() })[m
         }[m
[32m+[m[32m        composable(Routes.POLICY) {[m
[32m+[m[32m            MonitoringPolicyScreen([m
[32m+[m[32m                onboarding = false,[m
[32m+[m[32m                onAccept = {},[m
[32m+[m[32m                onBack = { nav.popBackStack() },[m
[32m+[m[32m            )[m
[32m+[m[32m        }[m
     }[m
[31m-}[m
[32m+[m[32m}[m
\ No newline at end of file[m
