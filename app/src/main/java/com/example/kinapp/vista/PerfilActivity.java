package com.example.kinapp.vista;

import androidx.appcompat.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;


import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.kinapp.R;
import com.example.kinapp.controlador.UsuarioController;
import com.example.kinapp.modelo.Usuario;

import android.view.WindowManager;

import com.example.kinapp.controlador.EspecialistaController;

/**
 * Actividad encargada de gestionar la información de perfil del usuario,
 * actualización de datos personales, preferencias del sistema y cierre de sesión.
 */
public class PerfilActivity extends ActividadAutenticada {

    private static final String PATRON_TELEFONO = "[+0-9 ]{8,20}";

    private TextView txtNombre;
    private TextView txtCorreo;
    private TextView txtTelefonoValor;
    private TextView txtFechaValor;
    private LinearLayout btnEditarTelefono;
    private LinearLayout btnEspecialista;
    private LinearLayout btnNotificacionesRutina;
    private LinearLayout btnPrivacidad;
    private LinearLayout btnCambiarPass;
    private Button btnCerrarSesion;
    private Switch switchNotificaciones;
    private BottomNavigationView bottomNav;
    private TextView txtKineAsignado;
    private IndicadorCarga indicador;

    /**
     * Inicializa los componentes de la interfaz de usuario del perfil, recupera los datos
     * almacenados y configura los escuchadores de eventos para preferencias y edición.
     *
     * @param savedInstanceState Estado guardado previo de la actividad.
     * @throws android.view.InflateException Si ocurre un error al cargar el diseño XML.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (UsuarioController.getUsuarioActual() == null) {
            return;
        }
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_perfil);
        indicador = new IndicadorCarga(this);

        txtNombre = findViewById(R.id.txt_nombre_perfil);
        txtCorreo = findViewById(R.id.txt_correo_valor);
        txtTelefonoValor = findViewById(R.id.txt_telefono_valor);
        txtFechaValor = findViewById(R.id.txt_fecha_valor);
        btnEditarTelefono = findViewById(R.id.btn_editar_telefono);
        btnEspecialista = findViewById(R.id.btn_especialista);
        btnNotificacionesRutina = findViewById(R.id.btn_notificaciones_rutina);
        btnPrivacidad = findViewById(R.id.btn_privacidad);
        btnCambiarPass = findViewById(R.id.btn_cambiar_pass);
        btnCerrarSesion = findViewById(R.id.btn_cerrar_sesion);
        switchNotificaciones = findViewById(R.id.switch_notificaciones);
        bottomNav = findViewById(R.id.barra_navegacion_perfil);
        txtKineAsignado = findViewById(R.id.txt_kine_asignado);
        btnEspecialista.setOnClickListener(v -> mostrarSelectorEspecialista());

        cargarDatosPerfil();

        SharedPreferences prefs = getSharedPreferences("KinAppPrefs", MODE_PRIVATE);
        boolean notifActivas = prefs.getBoolean("notificaciones_activas", true);
        if (switchNotificaciones != null) {
            switchNotificaciones.setChecked(notifActivas);

            switchNotificaciones.setOnCheckedChangeListener((buttonView, isChecked) -> {
                SharedPreferences.Editor editor = getSharedPreferences("KinAppPrefs", MODE_PRIVATE).edit();
                editor.putBoolean("notificaciones_activas", isChecked);
                editor.apply();

                if (isChecked) {
                    Toast.makeText(PerfilActivity.this, "Notificaciones habilitadas", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(PerfilActivity.this, "Notificaciones silenciadas", Toast.LENGTH_SHORT).show();
                }
            });
        }

        btnEditarTelefono.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlertDialog.Builder builder = new MaterialAlertDialogBuilder(PerfilActivity.this);
                builder.setTitle("Actualizar teléfono");
                final EditText input = new EditText(PerfilActivity.this);
                input.setInputType(InputType.TYPE_CLASS_PHONE);
                builder.setView(input);

                builder.setPositiveButton("Guardar", (dialog, which) -> {
                    String nuevoTel = input.getText().toString().trim();
                    if (!nuevoTel.matches(PATRON_TELEFONO)) {
                        Toast.makeText(PerfilActivity.this, "Ingresa un teléfono válido, por ejemplo +56 9 1234 5678", Toast.LENGTH_LONG).show();
                    } else {
                        UsuarioController.actualizarTelefono(nuevoTel, exito -> {
                            if (exito) {
                                cargarDatosPerfil();
                                Toast.makeText(PerfilActivity.this, "Teléfono actualizado", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(PerfilActivity.this, "Error al actualizar teléfono", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                });
                builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());
                builder.show();
            }
        });

        btnCambiarPass.setOnClickListener(v -> mostrarDialogoContrasena());
        btnPrivacidad.setOnClickListener(v -> mostrarDialogoPrivacidad());

        btnCerrarSesion.setOnClickListener(v -> {
            UsuarioController.cerrarSesion();
            Intent intent = new Intent(PerfilActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        NavegacionInferior.configurar(this, bottomNav, R.id.nav_perfil);
    }

    /**
     * Carga los datos actuales del usuario autenticado y los asigna a los componentes de texto de la vista.
     */
    private void cargarDatosPerfil() {
        Usuario u = UsuarioController.getUsuarioActual();
        if (u != null) {
            txtNombre.setText(u.getNombre());
            txtCorreo.setText(u.getCorreo());
            txtTelefonoValor.setText(u.getTelefono() != null && !u.getTelefono().isEmpty() ? u.getTelefono() : "No especificado");
            txtFechaValor.setText(u.getFechaNac() != null && !u.getFechaNac().isEmpty() ? u.getFechaNac() : "No especificada");
        }
        actualizarEspecialistaAsignado();
    }

    /**
     * Muestra un diálogo que pide la contraseña actual y la nueva, y solicita el cambio
     * a Firebase con reautenticación.
     */
    private void mostrarDialogoContrasena() {
        LinearLayout contenedor = new LinearLayout(this);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        int margen = (int) (20 * getResources().getDisplayMetrics().density);
        contenedor.setPadding(margen, margen / 2, margen, 0);

        EditText etActual = new EditText(this);
        etActual.setHint("Contraseña actual");
        etActual.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        contenedor.addView(etActual);

        EditText etNueva = new EditText(this);
        etNueva.setHint("Nueva contraseña (mínimo 6 caracteres)");
        etNueva.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        contenedor.addView(etNueva);

        new MaterialAlertDialogBuilder(this).setTitle("Cambiar contraseña").setView(contenedor).setPositiveButton("Actualizar", (dialogo, which) -> {
            String actual = etActual.getText().toString().trim();
            String nueva = etNueva.getText().toString().trim();
            if (actual.isEmpty() || nueva.length() < 6) {
                Toast.makeText(PerfilActivity.this, "Completa ambos campos; la nueva debe tener al menos 6 caracteres", Toast.LENGTH_LONG).show();
                return;
            }
            indicador.mostrar();
            UsuarioController.actualizarContrasena(actual, nueva, (exito, mensaje) -> {
                indicador.ocultar();
                Toast.makeText(PerfilActivity.this, exito ? "Contraseña actualizada con éxito" : mensaje, Toast.LENGTH_LONG).show();
            });
        }).setNegativeButton("Cancelar", (dialogo, which) -> dialogo.cancel()).show();
    }

    /**
     * Muestra en la fila "Especialista asignado" el nombre del especialista elegido, o una invitación
     * a elegir uno si el paciente todavía no tiene.
     */
    private void actualizarEspecialistaAsignado() {
        Usuario u = UsuarioController.getUsuarioActual();
        if (u == null || u.getEspecialistaId() == null) {
            txtKineAsignado.setText("Elegir especialista");
            return;
        }
        txtKineAsignado.setText("Cargando...");
        EspecialistaController.obtenerNombreEspecialista(u.getEspecialistaId(), nombre -> txtKineAsignado.setText(nombre != null ? nombre : "Elegir especialista"));
    }

    /**
     * Descarga el directorio de especialistas y muestra un diálogo para elegir uno. Al elegirlo,
     * vincula al paciente con ese especialista en Realtime Database.
     */
    private void mostrarSelectorEspecialista() {
        Usuario u = UsuarioController.getUsuarioActual();
        if (u == null) {
            return;
        }

        indicador.mostrar();
        EspecialistaController.listarEspecialistas(lista -> {
            indicador.ocultar();
            if (lista.isEmpty()) {
                Toast.makeText(PerfilActivity.this, "Aún no hay especialistas registrados", Toast.LENGTH_SHORT).show();
                return;
            }

            String[] nombres = new String[lista.size()];
            for (int i = 0; i < lista.size(); i++) {
                nombres[i] = lista.get(i).getNombre();
            }

            new MaterialAlertDialogBuilder(PerfilActivity.this).setTitle("Elige tu especialista").setItems(nombres, (dialogo, posicion) -> {
                indicador.mostrar();
                EspecialistaController.elegirEspecialista(u, lista.get(posicion), exito -> {
                indicador.ocultar();
                if (exito) {
                    actualizarEspecialistaAsignado();
                    Toast.makeText(PerfilActivity.this, "Especialista asignado", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(PerfilActivity.this, "No se pudo asignar el especialista", Toast.LENGTH_SHORT).show();
                }
            });
            }).show();
        });
    }

    /**
     * Muestra un resumen claro de qué datos usa KINAPP y quién puede verlos.
     */
    private void mostrarDialogoPrivacidad() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Tu privacidad")
                .setMessage("La cámara analiza tu movimiento en tiempo real dentro del teléfono. KINAPP no guarda fotos ni video.\n\n"
                        + "Tu historial de sesiones se guarda en este dispositivo y en tu cuenta.\n\n"
                        + "Solo tú y el especialista que elijas pueden ver tu información.\n\n"
                        + "Las capturas y la grabación de pantalla están bloqueadas en las pantallas con datos personales.")
                .setPositiveButton("Entendido", null)
                .show();
    }
}