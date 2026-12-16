package com.finca.pagopeones

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.finca.pagopeones.data.Planilla
import com.finca.pagopeones.ui.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val vm: PlanillaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Los PDF e imágenes compartidos son temporales: se borran al abrir la app (RT-10)
        if (savedInstanceState == null) com.finca.pagopeones.data.Archivos.limpiar(this)
        enableEdgeToEdge()
        setContent {
            TemaPlanilla {
                // Cada toque cuenta como uso, para el bloqueo por inactividad (RN-31)
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitPointerEventScope { while (true) { awaitPointerEvent(PointerEventPass.Initial); vm.tocar() } }
                }) {
                    LaunchedEffect(vm.sesion) {
                        while (vm.sesion != null) { delay(30_000); vm.revisarInactividad() }
                    }
                    val u = vm.sesion
                    when {
                        vm.paso != Planilla.PasoConfiguracion.LISTA -> PantallaConfiguracion(vm)
                        u == null -> PantallaIniciarSesion(vm)
                        vm.bloqueada -> PantallaBloqueada(vm)
                        u.debeCambiarClave -> PantallaClaveObligatoria(vm)
                        else -> {
                            BackHandler(enabled = vm.pila.size > 1) { vm.atras() }
                            when (vm.pantalla) {
                                Pantalla.INICIO -> PantallaInicio(vm)
                                Pantalla.JORNADA_EDITAR -> PantallaEditarJornada(vm)
                                Pantalla.JORNADAS -> PantallaJornadas(vm)
                                Pantalla.JORNADA -> PantallaJornada(vm)
                                Pantalla.TRABAJADORES -> PantallaTrabajadores(vm)
                                Pantalla.TRABAJADOR -> PantallaTrabajador(vm)
                                Pantalla.CULTIVOS -> PantallaCultivos(vm)
                                Pantalla.LOTE -> PantallaLote(vm)
                                Pantalla.ACTIVIDADES -> PantallaActividades(vm)
                                Pantalla.TARIFAS -> PantallaTarifas(vm)
                                Pantalla.TARIFA_NUEVA -> PantallaTarifaNueva(vm)
                                Pantalla.MI_CUENTA -> PantallaMiCuenta(vm)
                                Pantalla.CUENTAS -> PantallaCuentas(vm)
                                Pantalla.COMPROBANTE -> PantallaComprobante(vm)
                                Pantalla.PAGOS -> PantallaPagos(vm)
                                Pantalla.ESTADO_CUENTA -> PantallaEstadoCuenta(vm)
                                Pantalla.INFORMES -> PantallaInformes(vm)
                                Pantalla.VISTA_PDF -> PantallaVistaPdf(vm)
                                Pantalla.ADMINISTRACION -> PantallaAdministracion(vm)
                                Pantalla.BITACORA -> PantallaBitacora(vm)
                                Pantalla.AYUDA -> PantallaAyuda(vm)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.revisarInactividad()
    }
}
