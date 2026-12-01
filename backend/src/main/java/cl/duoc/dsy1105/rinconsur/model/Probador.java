package cl.duoc.dsy1105.rinconsur.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tabla "probadores". El JSON usa los mismos nombres que la app Android
 * (id, name, status, startedAt, itemCount, category, alertSent).
 */
@Entity
@Table(name = "probadores")
public class Probador {

    public static final String AVAILABLE = "AVAILABLE";
    public static final String OCCUPIED = "OCCUPIED";
    public static final String CLEANING = "CLEANING";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 40)
    private String name;

    /** AVAILABLE, OCCUPIED o CLEANING. */
    @Column(nullable = false, length = 20)
    private String status = AVAILABLE;

    /** Hora de ingreso en milisegundos; null si no está ocupado. */
    private Long startedAt;

    @Column(nullable = false)
    private int itemCount;

    @Column(nullable = false, length = 40)
    private String category = "";

    @Column(nullable = false)
    private boolean alertSent;

    public Probador() {}

    public Probador(String name) {
        this.name = name;
    }

    /** Deja el probador ocupado con los datos de la atención. */
    public void occupy(int itemCount, String category, long startedAt) {
        this.status = OCCUPIED;
        this.itemCount = itemCount;
        this.category = category;
        this.startedAt = startedAt;
        this.alertSent = false;
    }

    /** Borra los datos de la atención y deja el estado indicado. */
    public void clear(String newStatus) {
        this.status = newStatus;
        this.itemCount = 0;
        this.category = "";
        this.startedAt = null;
        this.alertSent = false;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getStartedAt() { return startedAt; }
    public void setStartedAt(Long startedAt) { this.startedAt = startedAt; }

    public int getItemCount() { return itemCount; }
    public void setItemCount(int itemCount) { this.itemCount = itemCount; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public boolean isAlertSent() { return alertSent; }
    public void setAlertSent(boolean alertSent) { this.alertSent = alertSent; }
}
