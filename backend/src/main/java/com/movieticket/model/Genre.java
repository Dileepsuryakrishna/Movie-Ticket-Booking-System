package com.movieticket.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "genre")
public class Genre extends BaseEntity {
    @Column(nullable = false, unique = true, length = 60)
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
