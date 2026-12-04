package com.example.kinapp.vista;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.kinapp.R;
import com.example.kinapp.controlador.UsuarioController;
import com.example.kinapp.modelo.Usuario;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.example.kinapp.controlador.RutinaController;
import com.example.kinapp.modelo.RutinaAsignada;
import com.google.firebase.database.ValueEventListener;
import com.example.kinapp.controlador.EspecialistaController;
import com.example.kinapp.controlador.ProgresoController;

/**
 * Actividad principal del panel de control de la aplicación.
 * Gestiona la navegación inferior, la visualización de rutinas asignadas
 * y el sistema de activación de notificaciones locales.
 */
public class PanelActivity extends ActividadAutenticada {

    private static final int REQUEST_NOTIFICATION_PERMISSION = 101;
    private static final long TIEMPO_ESPERA_RUTINA_MS = 4000L;
    private BottomNavigationView bottomNav;
    private TextView txtNombreUsuario;
    private TextView txtTituloRutina;
    private TextView txtInfoRutina;
    private ImageView btnNotificaciones;
    private Button btnComenzarTerapia;
    private LinearLayout btnCatalogo;
    private LinearLayout btnProgreso;
    private LinearLayout btnCamara;
    private LinearLayout btnMensajes;
    private ValueEventListener oyenteRutina;
    private RutinaAsignada rutinaActiva;
    private TextView txtRacha;
    private final Handler manejador = new Handler(Looper.getMainLooper());
    private ObjectAnimator pulsoCarga;
    private boolean rutinaCargada = false;

    /**
     * Inicializa los componentes visuales, recupera la sesión del usuario actual
     * y configura los escuchadores de eventos para la navegación y las alertas.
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
        setContentView(R.layout.activity_panel);

        txtNombreUsuario = findViewById(R.id.txt_nombreUsuario);
        txtTituloRutina = findViewById(R.id.txt_tituloRutina);
        txtInfoRutina = findViewById(R.id.txt_infoRutina);
        btnNotificaciones = findViewById(R.id.btn_notificaciones);
        btnComenzarTerapia = findViewById(R.id.btn_comenzarTerapia);
        btnCatalogo = findViewById(R.id.btn_catalogo_grid);
        btnProgreso = findViewById(R.id.btn_progreso_grid);
        btnCamara = findViewById(R.id.btn_camara_grid);
        btnMensajes = findViewById(R.id.btn_mensajes_grid);
        txtRacha = findViewById(R.id.txt_racha);

        if (savedInstanceState == null) {
            Animaciones.entradaEscalonada(btnCatalogo, btnProgreso, btnCamara, btnMensajes);
        }

        iniciarCargaDeRutina();

        Usuario u = UsuarioController.getUsuarioActual();
        if (u != null) {
            txtNombreUsuario.setText(u.getNombre());
        }

        btnNotificaciones.setOnClickListener(v -> verificarYDispararNotificacion());
        btnCatalogo.setOnClickListener(v -> startActivity(new Intent(PanelActivity.this, SesionesActivity.class)));
        btnMensajes.setOnClickListener(v -> abrirChat());

        btnCamara.setOnClickListener(v -> abrirCalibracion());
        btnComenzarTerapia.setOnClickListener(v -> abrirCalibracion());

        btnProgreso.setOnClickListener(v -> NavegacionInferior.abrir(this, ProgresoActivity.class));

        bottomNav = findViewById(R.id.barra_navegacion_panel);
        NavegacionInferior.configurar(this, bottomNav, R.id.nav_inicio);
    }

    /**
     * Verifica los permisos de notificación en tiempo de ejecución y comprueba
     * las preferencias del usuario antes de emitir la alerta local.
     */
    private void verificarYDispararNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATION_PERMISSION);
                return;
            }
        }

        SharedPreferences prefs = getSharedPreferences("KinAppPrefs", MODE_PRIVATE);
        boolean notifActivas = prefs.getBoolean("notificaciones_activas", true);

        if (!notifActivas) {
            Toast.makeText(this, "Las notificaciones están desactivadas en tu perfil", Toast.LENGTH_SHORT).show();
            return;
        }

        dispararNotificacionLocal("Recordatorio KinApp", "Tienes pendiente tu rutina de rehabilitación para hoy.");
    }

    /**
     * Construye y emite una notificación local en el dispositivo utilizando canales configurados.
     *
     * @param titulo Título descriptivo de la notificación.
     * @param mensaje Contenido o cuerpo de la notificación.
     */
    private void dispararNotificacionLocal(String titulo, String mensaje) {
        String CHANNEL_ID = "kinapp_canal_rutinas";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Rutinas KinApp";
            String description = "Canal para recordatorios de rehabilitación kinésica";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notificaciones)
                .setContentTitle(titulo)
                .setContentText(mensaje)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            notificationManager.notify(1, builder.build());
            Toast.makeText(this, "Notificación de prueba enviada", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Abre el chat con el especialista del paciente. Si todavía no eligió uno, lo invita a hacerlo
     * desde el perfil.
     */
    private void abrirChat() {
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario == null) {
            return;
        }
        if (usuario.getEspecialistaId() == null) {
            Toast.makeText(this, "Elige un especialista en tu perfil para chatear", Toast.LENGTH_SHORT).show();
            return;
        }
        EspecialistaController.obtenerNombreEspecialista(usuario.getEspecialistaId(), nombre -> {
            Intent intent = new Intent(PanelActivity.this, ChatActivity.class);
            intent.putExtra(ChatActivity.EXTRA_PACIENTE_ID, usuario.getUid());
            intent.putExtra(ChatActivity.EXTRA_ESPECIALISTA_ID, usuario.getEspecialistaId());
            intent.putExtra(ChatActivity.EXTRA_TITULO, nombre != null ? nombre : "Tu especialista");
            startActivity(intent);
        });
    }

    /**
     * Comienza a escuchar en tiempo real la rutina pendiente del paciente en Realtime Database.
     */
    @Override
    protected void onStart() {
        super.onStart();
        Usuario u = UsuarioController.getUsuarioActual();
        if (u != null) {
            oyenteRutina = RutinaController.escucharRutinaActiva(u.getUid(), rutina -> {
                finalizarCargaDeRutina();
                rutinaActiva = rutina;
                mostrarRutina(rutina);
            });
            ProgresoController.obtenerDiasDeRacha(this, racha -> txtRacha.setText(textoDeRacha(racha)));
        }
    }

    /**
     * Libera el escuchador de Realtime Database al salir de la pantalla para evitar fugas
     * y consumo innecesario de datos.
     */
    @Override
    protected void onStop() {
        super.onStop();
        Usuario u = UsuarioController.getUsuarioActual();
        if (u != null && oyenteRutina != null) {
            RutinaController.dejarDeEscuchar(u.getUid(), oyenteRutina);
            oyenteRutina = null;
        }
    }

    /**
     * Actualiza la tarjeta "Rutina de hoy" con la rutina asignada o, si no hay ninguna,
     * con la rutina libre de sentadillas.
     *
     * @param rutina Rutina pendiente del paciente, o null si no tiene ninguna.
     */
    private void mostrarRutina(RutinaAsignada rutina) {
        int repeticiones = rutina != null ? rutina.getRepeticiones() : RutinaAsignada.REPETICIONES_POR_DEFECTO;
        txtTituloRutina.setText(rutina != null ? rutina.getEjercicio() : "Sentadillas");
        txtInfoRutina.setText(rutina != null
                ? "Asignada por tu especialista · " + repeticiones + " reps"
                : "Cámara guiada · " + repeticiones + " reps");
    }

    /**
     * Abre la calibración enviando la meta de repeticiones y el identificador de la rutina asignada.
     */
    private void abrirCalibracion() {
        Intent intent = new Intent(PanelActivity.this, CalibracionSensorActivity.class);
        intent.putExtra(RutinaAsignada.EXTRA_META, rutinaActiva != null
                ? rutinaActiva.getRepeticiones() : RutinaAsignada.REPETICIONES_POR_DEFECTO);
        if (rutinaActiva != null) {
            intent.putExtra(RutinaAsignada.EXTRA_RUTINA_ID, rutinaActiva.getId());
        }
        startActivity(intent);
    }

    /**
     * Muestra un estado de carga en la tarjeta de rutina mientras Firebase responde. Si la
     * respuesta tarda más de unos segundos (por ejemplo, sin conexión) vuelve a la rutina libre.
     */
    private void iniciarCargaDeRutina() {
        txtTituloRutina.setText("Buscando tu rutina");
        txtInfoRutina.setText("");
        pulsoCarga = Animaciones.iniciarPulsoCarga(txtTituloRutina);
        manejador.postDelayed(() -> {
            if (!rutinaCargada) {
                finalizarCargaDeRutina();
                mostrarRutina(null);
            }
        }, TIEMPO_ESPERA_RUTINA_MS);
    }

    /**
     * Detiene el latido de carga de la tarjeta de rutina y registra que ya hubo una respuesta.
     */
    private void finalizarCargaDeRutina() {
        rutinaCargada = true;
        Animaciones.detenerPulsoCarga(pulsoCarga, txtTituloRutina);
        pulsoCarga = null;
    }

    /**
     * Redacta el mensaje de constancia según los días consecutivos entrenados.
     *
     * @param racha Días consecutivos con al menos una sesión.
     * @return Texto motivacional para el panel.
     */
    private String textoDeRacha(int racha) {
        if (racha <= 0) {
            return "Haz tu rutina hoy y empieza una racha";
        }
        return racha == 1 ? "1 día seguido de constancia" : racha + " días seguidos de constancia";
    }

    /**
     * Cancela las tareas pendientes del manejador para no tocar vistas de una pantalla destruida.
     */
    @Override
    protected void onDestroy() {
        manejador.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}