package mx.edu.uth.gps360.dto;

import com.google.gson.annotations.SerializedName;

public class Coordenada {
    private String latitud;
    private String longitud;
    @SerializedName("fecha_registro")
    private String fechaRegistro;

    public String getLatitud() { return latitud; }
    public void setLatitud(String latitud) { this.latitud = latitud; }
    public String getLongitud() { return longitud; }
    public void setLongitud(String longitud) { this.longitud = longitud; }
    public String getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(String fechaRegistro) { this.fechaRegistro = fechaRegistro; }
}
