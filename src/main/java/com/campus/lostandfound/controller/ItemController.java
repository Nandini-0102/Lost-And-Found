package com.campus.lostandfound.controller;

import com.campus.lostandfound.model.*;
import com.campus.lostandfound.repository.*;
import com.campus.lostandfound.service.FileStorageService;
import com.campus.lostandfound.service.ClaimService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Controller
@RequestMapping("/items")
public class ItemController {
    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "Mobile Phone", "Laptop", "Wallet", "ID Card", "Keys", "Bag", "Water Bottle", "Earphones", "Other");
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final ClaimAttemptRepository claimAttemptRepository;

    public ItemController(ItemRepository itemRepository, UserRepository userRepository,
                          FileStorageService fileStorageService, ClaimAttemptRepository claimAttemptRepository) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.claimAttemptRepository = claimAttemptRepository;
    }

    @GetMapping("/report-lost") public String reportLost() { return "report-lost"; }
    @GetMapping("/report-found") public String reportFound() { return "report-found"; }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Authentication authentication, RedirectAttributes flash,
                           org.springframework.ui.Model model) {
        Item item = itemRepository.findById(id).orElse(null);
        User user = userRepository.findByRollNumber(authentication.getName()).orElseThrow();
        if (item == null || item.getReporter() == null || !item.getReporter().getId().equals(user.getId())
                || item.getStatus() == ItemStatus.CLAIMED) {
            flash.addFlashAttribute("error", "This report cannot be edited.");
            return "redirect:/my-reports";
        }
        model.addAttribute("item", item);
        return "edit-report";
    }

    @PostMapping("/{id}/edit")
    public String updateReport(@PathVariable Long id, @RequestParam String category,
                               @RequestParam(required = false) String otherCategory,
                               @RequestParam String location, @RequestParam String description,
                               Authentication authentication, RedirectAttributes flash) {
        Item item = itemRepository.findById(id).orElse(null);
        User user = userRepository.findByRollNumber(authentication.getName()).orElseThrow();
        if (item == null || item.getReporter() == null || !item.getReporter().getId().equals(user.getId())
                || item.getStatus() == ItemStatus.CLAIMED || !ALLOWED_CATEGORIES.contains(category)
                || location == null || location.isBlank() || location.trim().length() > 120
                || description == null || description.isBlank() || description.length() > 500
                || (category.equals("Other") && (otherCategory == null || otherCategory.isBlank()))) {
            flash.addFlashAttribute("error", "Report could not be updated. Check the values and try again.");
            return "redirect:/my-reports";
        }
        item.setCategory(category);
        item.setOtherCategory(category.equals("Other") ? otherCategory.trim() : null);
        item.setLocation(location.trim());
        item.setDescription(description.trim());
        itemRepository.save(item);
        flash.addFlashAttribute("success", "Report updated.");
        return "redirect:/my-reports";
    }

    @PostMapping("/{id}/delete")
    public String deleteOwnReport(@PathVariable Long id, Authentication authentication, RedirectAttributes flash) {
        Item item = itemRepository.findById(id).orElse(null);
        User user = userRepository.findByRollNumber(authentication.getName()).orElseThrow();
        if (item == null || item.getReporter() == null || !item.getReporter().getId().equals(user.getId())
                || item.getStatus() == ItemStatus.CLAIMED) {
            flash.addFlashAttribute("error", "This report cannot be deleted.");
            return "redirect:/my-reports";
        }
        fileStorageService.deleteStoredFile(item.getPhotoPath());
        claimAttemptRepository.deleteByItemId(id);
        itemRepository.delete(item);
        flash.addFlashAttribute("success", "Report deleted.");
        return "redirect:/my-reports";
    }

    @PostMapping("/report")
    public String submitReport(@RequestParam String reportType,
                               @RequestParam String category,
                               @RequestParam(required = false) String otherCategory,
                               @RequestParam String location,
                               @RequestParam String description,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateLostFound,
                               @RequestParam(required = false) MultipartFile photo,
                               @RequestParam(required = false) List<String> features,
                               Authentication authentication, RedirectAttributes redirectAttrs) {

        ReportType type;
        try {
            type = ReportType.valueOf(reportType.trim().toUpperCase());
        } catch (RuntimeException invalid) {
            redirectAttrs.addFlashAttribute("error", "Choose a valid report type.");
            return "redirect:/dashboard";
        }
        boolean found = type == ReportType.FOUND;
        String back = found ? "redirect:/items/report-found" : "redirect:/items/report-lost";

        if (category == null || !ALLOWED_CATEGORIES.contains(category)) {
            redirectAttrs.addFlashAttribute("error", "Choose a valid category.");
            return back;
        }
        if (location == null || location.isBlank() || location.trim().length() > 120) {
            redirectAttrs.addFlashAttribute("error", "Location is required and must be 120 characters or fewer.");
            return back;
        }
        if (description == null || description.isBlank() || description.length() > 500) {
            redirectAttrs.addFlashAttribute("error", "Description is required and must be 500 characters or fewer.");
            return back;
        }
        if (otherCategory != null && otherCategory.length() > 100) {
            redirectAttrs.addFlashAttribute("error", "Other category must be 100 characters or fewer.");
            return back;
        }
        if ("Other".equals(category) && (otherCategory == null || otherCategory.isBlank())) {
            redirectAttrs.addFlashAttribute("error", "Please describe the item category.");
            return back;
        }
        if (description.length() > 500) {
            redirectAttrs.addFlashAttribute("error", "Description must be 500 characters or fewer.");
            return back;
        }
        if (dateLostFound != null && dateLostFound.isAfter(LocalDate.now())) {
            redirectAttrs.addFlashAttribute("error", "Date cannot be in the future.");
            return back;
        }

        Item item = new Item();
        if (found) {
            // Finder must give 5 hidden identifying features, otherwise the item could never be verified.
            List<String> clean = features == null ? List.of()
                    : features.stream().filter(f -> f != null && !f.isBlank()).map(String::trim).toList();
            if (clean.size() != 5 || clean.stream().anyMatch(f -> f.length() > 120)) {
                redirectAttrs.addFlashAttribute("error", "Please enter all 5 identifying features.");
                return back;
            }
            for (String f : clean) item.getFeatures().add(new ItemFeature(f));
        }

        try {
            if (photo != null && !photo.isEmpty()) item.setPhotoPath(fileStorageService.storeFile(photo));
        } catch (IllegalArgumentException ex) {
            redirectAttrs.addFlashAttribute("error", ex.getMessage());
            return back;
        }

        User user = userRepository.findByRollNumber(authentication.getName()).orElseThrow();
        item.setReporter(user);
        item.setReportType(type);
        item.setCategory(category);
        item.setOtherCategory(otherCategory);
        item.setLocation(location.trim());
        item.setDescription(description);
        item.setDateLostFound(dateLostFound != null ? dateLostFound : LocalDate.now());
        item.setStatus(found ? ItemStatus.AWAITING_SECURITY : ItemStatus.LOST);

        itemRepository.save(item);
        redirectAttrs.addFlashAttribute("success", "Item reported successfully!");
        return "redirect:/dashboard";
    }
}
