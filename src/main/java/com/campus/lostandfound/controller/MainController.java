package com.campus.lostandfound.controller;

import com.campus.lostandfound.model.*;
import com.campus.lostandfound.repository.ItemRepository;
import com.campus.lostandfound.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import java.util.Locale;

@Controller
public class MainController {
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public MainController(ItemRepository itemRepository, UserRepository userRepository) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/")
    public String root() { return "redirect:/dashboard"; }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String q,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) String type,
                            @RequestParam(defaultValue = "0") int page,
                            Authentication authentication, Model model) {
        ItemStatus selectedStatus = parse(ItemStatus.class, status);
        ReportType selectedType = parse(ReportType.class, type);
        Page<Item> results = itemRepository.search(
                q == null || q.isBlank() ? null : q.trim(),
                selectedStatus, selectedType,
                PageRequest.of(Math.max(0, Math.min(page, 1000)), 20, Sort.by(Sort.Direction.DESC, "id")));
        model.addAttribute("items", results.getContent());
        model.addAttribute("itemPage", results);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("selectedStatus", status == null ? "" : status);
        model.addAttribute("selectedType", type == null ? "" : type);

        User user = userRepository.findByRollNumber(authentication.getName()).orElseThrow();
        List<Item> lost = itemRepository.findByReporterIdAndReportTypeOrderByIdDesc(user.getId(), ReportType.LOST);
        List<Item> availableFound = itemRepository.findByStatusOrderByIdDesc(ItemStatus.FOUND);
        List<Item> matchingFound = lost.stream().flatMap(lostItem -> availableFound.stream()
                .filter(foundItem -> foundItem.getDisplayCategory() != null
                        && foundItem.getDisplayCategory().equalsIgnoreCase(lostItem.getDisplayCategory())))
                .distinct().limit(5).toList();
        model.addAttribute("matchingFound", matchingFound);
        return "index";
    }

    @GetMapping("/my-reports")
    public String myReports(Authentication authentication, Model model) {
        User user = userRepository.findByRollNumber(authentication.getName()).orElseThrow();
        model.addAttribute("items", itemRepository.findByReporterId(user.getId()));
        return "my-reports";
    }

    @GetMapping("/403")
    public String accessDenied() { return "error/403"; }

    private <T extends Enum<T>> T parse(Class<T> type, String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
