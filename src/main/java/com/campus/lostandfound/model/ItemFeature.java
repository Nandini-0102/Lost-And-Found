package com.campus.lostandfound.model;
import jakarta.persistence.*;
@Entity
public class ItemFeature {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String featureText;
    public ItemFeature() {} public ItemFeature(String featureText) { this.featureText = featureText; }
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public String getFeatureText() { return featureText; } public void setFeatureText(String featureText) { this.featureText = featureText; }
}