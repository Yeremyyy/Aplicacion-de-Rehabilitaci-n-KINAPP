package com.example.kinapp.vista;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.kinapp.R;
import com.example.kinapp.controlador.AppExecutors;
import com.example.kinapp.controlador.UsuarioController;
import com.example.kinapp.controlador.ValidacionUtil;

import java.io.IOException;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import android.content.Intent;
import android.util.Patterns;
import com.example.kinapp.modelo.Usuario;

/**
 * Actividad encargada del registro de nuevos usuarios y especialistas en el sistema.
 * Gestiona validaciones de formulario, geolocalización por hardware y persistencia asíncrona.
 */
public class RegistroActivity extends AppCompatActivity {

    private static final int REQUEST_LOCATION_PERMISSION = 100;
    private ImageView btnVolver;
    private RadioGroup rgTipoUsuario;
    private RadioButton rbPaciente;
    private RadioButton rbEspecialista;
    private EditText etNombre;
    private EditText etFechaNac;
    private EditText etCorreo;
    private LinearLayout layoutEspecialista;
    private EditText etRut;
    private EditText etRegistroSis;
    private EditText etInstitucion;
    private EditText etPass;
    private EditText etPassConfirmar;
    private CheckBox chkTerminos;
    private Button btnRegistrar;
    private ImageView btnObtenerUbicacion;
    private TextView txtUbicacionDetectada;
    private String ubicacionFinal = "No especificada";
    private IndicadorCarga indicador;

    /**
     * Inicializa los componentes de la interfaz de registro, calendarios,
     * gestión de ubicación y lógica de validación de campos.
     *
     * @param savedInstanceState Estado guardado previo de la actividad.
     * @throws android.view.InflateException Si falla la carga del layout XML.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_registro);
        indicador = new IndicadorCarga(this);

        btnVolver = findViewById(R.id.btn_volver_registro);
        rgTipoUsuario = findViewById(R.id.rg_tipo_usuario);
        rbPaciente = findViewById(R.id.rb_paciente);
        rbEspecialista = findViewById(R.id.rb_especialista);
        etNombre = findViewById(R.id.input_nombre);
        etFechaNac = findViewById(R.id.input_fecha_nac);
        etCorreo = findViewById(R.id.input_correo_registro);
        layoutEspecialista = findViewById(R.id.layout_datos_especialista);
        etRut = findViewById(R.id.input_rut_especialista);
        etRegistroSis = findViewById(R.id.input_registro_sis);
        etInstitucion = findViewById(R.id.input_institucion);
        etPass = findViewById(R.id.input_pass_registro);
        etPassConfirmar = findViewById(R.id.input_pass_confirmar);
        chkTerminos = findViewById(R.id.chk_terminos);
        btnRegistrar = findViewById(R.id.btn_registrar);
        btnObtenerUbicacion = findViewById(R.id.btn_obtener_ubicacion);
        txtUbicacionDetectada = findViewById(R.id.txt_ubicacion_detectada);

        btnVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        rgTipoUsuario.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.rb_especialista) {
                    layoutEspecialista.setVisibility(View.VISIBLE);
                } else {
                    layoutEspecialista.setVisibility(View.GONE);
                }
            }
        });

        etFechaNac.setFocusable(false);
        etFechaNac.setClickable(true);
        etFechaNac.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar calc = Calendar.getInstance();
                int year = calc.get(Calendar.YEAR);
                int month = calc.get(Calendar.MONTH);
                int day = calc.get(Calendar.DAY_OF_MONTH);

                DatePickerDialog dialog = new DatePickerDialog(RegistroActivity.this, (view, y, m, d) -> {
                    String date = String.format(Locale.US, "%02d/%02d/%04d", d, m + 1, y);
                    etFechaNac.setText(date);
                }, year, month, day);
                dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
                dialog.show();
            }
        });

        btnObtenerUbicacion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                solicitarUbicacion();
            }
        });

        btnRegistrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nombre = etNombre.getText().toString().trim();
                String correo = etCorreo.getText().toString().trim();
                String pass = etPass.getText().toString().trim();
                String passConf = etPassConfirmar.getText().toString().trim();
                String fecha = etFechaNac.getText().toString().trim();

                if (nombre.isEmpty() || correo.isEmpty() || pass.isEmpty() || passConf.isEmpty() || fecha.isEmpty()) {
                    Toast.makeText(RegistroActivity.this, "Llena los campos obligatorios", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!pass.equals(passConf)) {
                    Toast.makeText(RegistroActivity.this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!chkTerminos.isChecked()) {
                    Toast.makeText(RegistroActivity.this, "Debes aceptar los términos y condiciones", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
                    Toast.makeText(RegistroActivity.this, "El correo no tiene un formato válido", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (pass.length() < 6) {
                    Toast.makeText(RegistroActivity.this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show();
                    return;
                }

                boolean esEspecialista = rbEspecialista.isChecked();
                String rol = esEspecialista ? Usuario.ROL_ESPECIALISTA : Usuario.ROL_PACIENTE;
                Map<String, String> datosProfesionales = null;
                if (esEspecialista) {
                    String rut = etRut.getText().toString().trim();
                    String registroSis = etRegistroSis.getText().toString().trim();
                    String institucion = etInstitucion.getText().toString().trim();

                    if (!ValidacionUtil.esRutValido(rut)) {
                        Toast.makeText(RegistroActivity.this, "El RUT no es válido. Revisa el dígito verificador", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (registroSis.isEmpty() || registroSis.length() > 30) {
                        Toast.makeText(RegistroActivity.this, "Ingresa tu número de registro SIS (máximo 30 caracteres)", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (institucion.isEmpty() || institucion.length() > 100) {
                        Toast.makeText(RegistroActivity.this, "Ingresa la institución donde trabajas (máximo 100 caracteres)", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    datosProfesionales = new HashMap<>();
                    datosProfesionales.put("rut", ValidacionUtil.formatearRut(rut));
                    datosProfesionales.put("registroSis", registroSis);
                    datosProfesionales.put("institucion", institucion);
                }
                btnRegistrar.setEnabled(false);
                indicador.mostrar();

                UsuarioController.registrarUsuario(correo, pass, nombre, fecha, ubicacionFinal, rol, datosProfesionales, (exito, mensaje) -> {
                    indicador.ocultar();
                    if (exito) {
                        Toast.makeText(RegistroActivity.this, "Cuenta creada con éxito", Toast.LENGTH_SHORT).show();
                        Class<?> destino = Usuario.ROL_ESPECIALISTA.equals(rol) ? EspecialistaActivity.class : PanelActivity.class;
                        Intent intent = new Intent(RegistroActivity.this, destino);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        btnRegistrar.setEnabled(true);
                        Toast.makeText(RegistroActivity.this, mensaje, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    /**
     * Solicita los permisos necesarios de hardware para acceder a la ubicación GPS.
     */
    private void solicitarUbicacion() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION_PERMISSION);
        } else {
            obtenerCoordenadas();
        }
    }

    /**
     * Obtiene la última posición conocida utilizando GPS o red móvil.
     */
    @SuppressLint("MissingPermission")
    private void obtenerCoordenadas() {
        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        boolean hayGps = locationManager != null && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean hayRed = locationManager != null && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        if (!hayGps && !hayRed) {
            Toast.makeText(this, "Por favor, enciende la ubicación de tu teléfono", Toast.LENGTH_LONG).show();
            return;
        }

        Location location = hayGps ? locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) : null;
        if (location == null && hayRed) {
            location = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        }

        if (location != null) {
            traducirCoordenadas(location.getLatitude(), location.getLongitude());
        } else {
            Toast.makeText(this, "Buscando tu ubicación. Intenta de nuevo en unos segundos.", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Convierte coordenadas en una dirección legible. La geocodificación consulta un servicio de
     * red, por lo que se ejecuta en un hilo secundario para no bloquear la interfaz (ANR) y el
     * resultado se publica en el hilo principal. Si no hay ciudad o el servicio falla, se usan
     * las coordenadas como texto.
     *
     * @param lat Latitud en grados decimales.
     * @param lon Longitud en grados decimales.
     */
    private void traducirCoordenadas(double lat, double lon) {
        indicador.mostrar();
        Context contexto = getApplicationContext();
        AppExecutors.getInstance().networkIO().execute(() -> {
            String legible = null;
            try {
                Geocoder geocoder = new Geocoder(contexto, Locale.getDefault());
                List<Address> direcciones = geocoder.getFromLocation(lat, lon, 1);
                if (direcciones != null && !direcciones.isEmpty()) {
                    legible = describirDireccion(direcciones.get(0));
                }
            } catch (IOException e) {
                legible = null;
            }
            final String resultado = legible != null ? legible : formatearCoordenadas(lat, lon);
            AppExecutors.getInstance().mainThread().execute(() -> {
                indicador.ocultar();
                ubicacionFinal = resultado;
                txtUbicacionDetectada.setText(resultado);
                Toast.makeText(RegistroActivity.this, "Ubicación detectada: " + resultado, Toast.LENGTH_SHORT).show();
            });
        });
    }

    /**
     * Resume una dirección como "Ciudad, País", usando la comuna, la provincia o la región
     * cuando el servicio no informa la localidad.
     *
     * @param direccion Dirección devuelta por el Geocoder.
     * @return Texto legible o null si la dirección no trae ciudad ni país.
     */
    private String describirDireccion(Address direccion) {
        String ciudad = primerValorNoVacio(direccion.getLocality(), direccion.getSubAdminArea(), direccion.getAdminArea());
        String pais = direccion.getCountryName();
        if (ciudad == null) {
            return pais;
        }
        return pais != null ? ciudad + ", " + pais : ciudad;
    }

    /**
     * Devuelve el primer texto que no sea nulo ni esté en blanco.
     *
     * @param valores Textos candidatos, en orden de preferencia.
     * @return Primer texto útil sin espacios laterales, o null si no hay ninguno.
     */
    private String primerValorNoVacio(String... valores) {
        for (String valor : valores) {
            if (valor != null && !valor.trim().isEmpty()) {
                return valor.trim();
            }
        }
        return null;
    }

    /**
     * Da formato de texto a un par de coordenadas con cuatro decimales.
     *
     * @param lat Latitud en grados decimales.
     * @param lon Longitud en grados decimales.
     * @return Texto con el formato "Lat: -20.2307, Lon: -70.1357".
     */
    private String formatearCoordenadas(double lat, double lon) {
        return String.format(Locale.US, "Lat: %.4f, Lon: %.4f", lat, lon);
    }

    /**
     * Gestiona la respuesta del usuario ante la solicitud de permisos en tiempo de ejecución.
     */
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                obtenerCoordenadas();
            } else {
                Toast.makeText(this, "Permiso de ubicación denegado", Toast.LENGTH_SHORT).show();
            }
        }
    }
}