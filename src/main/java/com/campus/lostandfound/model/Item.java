package com.campus.lostandfound.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Item {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private User reporter;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReportType reportType;
    @Column(nullable = false, length = 40)
    private String category;
    @Column(length = 100)
    private String otherCategory;
    @Column(nullable = false, length = 120)
    private String location;
    private LocalDate dateLostFound;
    @Column(length = 500)
    private String description;
    private String photoPath;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ItemStatus status;
    private LocalDateTime pendingSince;
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "item_id")
    private List<ItemFeature> features = new ArrayList<>();

    public String getDisplayCategory() {
        return ("Other".equals(category) && otherCategory != null && !otherCategory.isBlank()) ? otherCategory : category;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getReporter() { return reporter; }
    public void setReporter(User reporter) { this.reporter = reporter; }
    public ReportType getReportType() { return reportType; }
    public void setReportType(ReportType reportType) { this.reportType = reportType; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getOtherCategory() { return otherCategory; }
    public void setOtherCategory(String otherCategory) { this.otherCategory = otherCategory; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public LocalDate getDateLostFound() { return dateLostFound; }
    public void setDateLostFound(LocalDate dateLostFound) { this.dateLostFound = dateLostFound; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
    public ItemStatus getStatus() { return status; }
    public void setStatus(ItemStatus status) { this.status = status; }
    public LocalDateTime getPendingSince() { return pendingSince; }
    public void setPendingSince(LocalDateTime pendingSince) { this.pendingSince = pendingSince; }
    public List<ItemFeature> getFeatures() { return features; }
    public void setFeatures(List<ItemFeature> features) { this.features = features; }
}