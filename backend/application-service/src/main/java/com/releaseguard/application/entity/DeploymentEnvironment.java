package com.releaseguard.application.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import com.releaseguard.application.model.*;

@Entity
@Table(name="environments", uniqueConstraints=@UniqueConstraint(columnNames={"application_id","code"}))
public class DeploymentEnvironment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="application_id", nullable=false)
    private Application application;
    @Column(nullable=false)
    private String code;
    @Column(nullable=false)
    private String name;
    @Column(nullable=false)
    private boolean active;
    public Long getId() { return id; }
    public Application getApplication() { return application; }
    public void setApplication(Application value) { this.application = value; }
    public String getCode() { return code; }
    public void setCode(String value) { this.code = value; }
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }
    public boolean isActive() { return active; }
    public void setActive(boolean value) { this.active = value; }
}
