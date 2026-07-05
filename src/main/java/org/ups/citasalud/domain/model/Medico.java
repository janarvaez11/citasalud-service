package org.ups.citasalud.domain.model;

import java.util.UUID;

public class Medico {

    private final UUID id;
    private final String nombre;
    private final String especialidad;
    private final boolean disponibleEnLinea;

    public Medico(UUID id, String nombre, String especialidad, boolean disponibleEnLinea) {
        this.id = id;
        this.nombre = nombre;
        this.especialidad = especialidad;
        this.disponibleEnLinea = disponibleEnLinea;
    }

    public UUID getId() { return id; }
    public String getNombre() { return nombre; }
    public String getEspecialidad() { return especialidad; }
    public boolean isDisponibleEnLinea() { return disponibleEnLinea; }
}
