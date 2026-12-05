package edu.wsu.capstone.app.action;

import jakarta.persistence.*;
import java.time.Instant;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "Actions")
public class Actions {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int action_id;

    @NotNull
    @Column(name = "action_name", nullable = false)
    private String actionName;

    @Column(nullable = false)
    private String description;

    protected Actions() {}
    public Actions(String actionName, String description) {
        this.actionName = actionName;
        this.description = description;
    }

    public int getActionId() { return action_id; }
    public String getActionName() { return actionName; }
    public String getDescription() { return description; }
}
