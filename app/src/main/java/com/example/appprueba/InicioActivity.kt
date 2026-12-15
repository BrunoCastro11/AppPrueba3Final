package com.example.appprueba

import com.example.appprueba.viewmodel.FotoAlumnoViewModel
import com.example.appprueba.viewmodel.SincronizacionViewModel
import com.example.appprueba.data.ServicioLocal
import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.appprueba.data.BaseDatos
import com.example.appprueba.ui.screens.PantallaInicio
import com.example.appprueba.ui.theme.AppPruebaTheme
import com.example.appprueba.viewmodel.CalificacionesViewModel
import com.example.appprueba.viewmodel.DocumentosViewModel
import com.example.appprueba.viewmodel.EvaluarRubricaViewModel
import com.example.appprueba.viewmodel.FeriadosViewModel
import com.example.appprueba.viewmodel.InicioViewModel
import com.example.appprueba.viewmodel.RubricasViewModel

class InicioActivity : ComponentActivity() {

    private val inicioVm: InicioViewModel by viewModels()
    private val documentosVm: DocumentosViewModel by viewModels { FabricaDocumentos(application) }
    private val calificacionesVm: CalificacionesViewModel by viewModels()
    private val rubricasVm: RubricasViewModel by viewModels()
    private val evaluarVm: EvaluarRubricaViewModel by viewModels()
    private val feriadosVm: FeriadosViewModel by viewModels()
    private val sincronizacionVm: SincronizacionViewModel by viewModels()
    private val fotoVm: FotoAlumnoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val id = intent.getLongExtra("id", 0L)
        val nombre = intent.getStringExtra("nombre") ?: ""
        val correo = intent.getStringExtra("correo") ?: ""
        val rol = intent.getStringExtra("rol") ?: ""

        // Almacenamiento local y cola de cambios: se inician antes que los ViewModels que los usan.
        ServicioLocal.iniciar(applicationContext)
        ServicioLocal.actual?.usarCuenta(correo)

        inicioVm.iniciar(id, nombre, correo, rol)
        documentosVm.iniciar(correo)
        calificacionesVm.iniciar(correo)
        rubricasVm.iniciar(correo)
        evaluarVm.iniciar(correo)
        feriadosVm.iniciar()
        sincronizacionVm.iniciar()

        setContent {
            AppPruebaTheme {
                PantallaInicio(inicioVm, documentosVm, calificacionesVm, rubricasVm, evaluarVm, feriadosVm, sincronizacionVm, fotoVm)
            }
        }
    }
}

/** Entrega al DocumentosViewModel el DAO real de Room (en las pruebas se le pasa uno falso). */
private class FabricaDocumentos(private val app: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        DocumentosViewModel(BaseDatos.obtener(app).documentoDao()) as T
}
