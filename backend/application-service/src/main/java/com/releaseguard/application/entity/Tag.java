package com.releaseguard.application.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import com.releaseguard.application.model.*;

@Entity
@Table(name="tags")
public class Tag {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, unique=true)
    private String label;
    public Long getId() { return id; }
    public String getLabel() { return label; }
    public void setLabel(String value) { this.label = value; }
}
