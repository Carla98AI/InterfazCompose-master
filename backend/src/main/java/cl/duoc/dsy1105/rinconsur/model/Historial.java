package cl.duoc.dsy1105.rinconsur.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Tabla "historial_usos": una fila por cada utilización de un probador.
 * El JSON expone "roomId" igual que la app; la relación ManyToOne solo
 * existe para que MySQL cree la llave foránea hacia probadores.
 */
@Entity
@Table(name = "historial_usos")
public class Historial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** FK -> probadores.id */
    @Column(name = "room_id", nullable = false)
    private Integer roomId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", insertable = false, updatable = false)
    private Probador probador;

    /** Hora de entrada en milisegundos. */
    @Column(nullable = false)
    private Long entryTime;

    /** Hora de salida en milisegundos; null mientras el uso sigue abierto. */
    private Long exitTime;

    @Column(nullable = false)
    private int itemCount;

    @Column(nullable = false, length = 40)
    private String category;

    /** Indica si el registro fue corregido después de crearse. */
    @Column(nullable = false)
    private boolean wasEdited;

    public Historial() {}

    public Historial(Integer roomId, Long entryTime, Long exitTime, int itemCount, String category) {
        this.roomId = roomId;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.itemCount = itemCount;
        this.category = category;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getRoomId() { return roomId; }
    public void setRoomId(Integer roomId) { this.roomId = roomId; }

    public Long getEntryTime() { return entryTime; }
    public void setEntryTime(Long entryTime) { this.entryTime = entryTime; }

    public Long getExitTime() { return exitTime; }
    public void setExitTime(Long exitTime) { this.exitTime = exitTime; }

    public int getItemCount() { return itemCount; }
    public void setItemCount(int itemCount) { this.itemCount = itemCount; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public boolean isWasEdited() { return wasEdited; }
    public void setWasEdited(boolean wasEdited) { this.wasEdited = wasEdited; }
}
