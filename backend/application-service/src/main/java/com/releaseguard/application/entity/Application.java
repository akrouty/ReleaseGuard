package com.releaseguard.application.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import com.releaseguard.application.model.*;

@Entity
@Table(name="applications")
public class Application {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, unique=true)
    private String code;
    @Column(nullable=false)
    private String name;

    private String description;

    private String repositoryUrl;
    @Column(nullable=false)
    private boolean active;
    @Column(nullable=false)
    private Instant createdAt;
    @ManyToMany @JoinTable(name="application_tags", joinColumns=@JoinColumn(name="application_id"), inverseJoinColumns=@JoinColumn(name="tag_id"))
    private Set<Tag> tags;
    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String value) { this.code = value; }
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }
    public String getRepositoryUrl() { return repositoryUrl; }
    public void setRepositoryUrl(String value) { this.repositoryUrl = value; }
    public boolean isActive() { return active; }
    public void setActive(boolean value) { this.active = value; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant value) { this.createdAt = value; }
    public Set<Tag> getTags() { return tags; }
    public void setTags(Set<Tag> value) { this.tags = value; }
}
