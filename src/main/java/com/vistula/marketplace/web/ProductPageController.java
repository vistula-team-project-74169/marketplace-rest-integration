package com.vistula.marketplace.web;

import com.vistula.marketplace.AppProperties;
import com.vistula.marketplace.external.PartnerApiClient;
import com.vistula.marketplace.external.PartnerProperties;
import com.vistula.marketplace.product.Product;
import com.vistula.marketplace.product.ProductNotFoundException;
import com.vistula.marketplace.product.ProductRequest;
import com.vistula.marketplace.product.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Web interface (HTML pages rendered on the server with Thymeleaf).
 */
@Controller
public class ProductPageController {

    private final ProductService service;
    private final PartnerApiClient partnerApiClient;
    private final AppProperties app;
    private final PartnerProperties partner;

    public ProductPageController(ProductService service, PartnerApiClient partnerApiClient,
                                 AppProperties app, PartnerProperties partner) {
        this.service = service;
        this.partnerApiClient = partnerApiClient;
        this.app = app;
        this.partner = partner;
    }

    @ModelAttribute
    void common(Model model) {
        model.addAttribute("app", app);
        model.addAttribute("partner", partner);
    }

    /** Home page: "Our products" (local DB) and "External supplier products" (partner API). */
    @GetMapping("/")
    public String index(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("products", service.findAll(q));
        model.addAttribute("external", partnerApiClient.fetchProducts());
        return "index";
    }

    @GetMapping("/products/new")
    public String newForm(Model model) {
        model.addAttribute("form", new ProductRequest());
        model.addAttribute("productId", null);
        return "product-form";
    }

    @PostMapping("/products")
    public String create(@Valid @ModelAttribute("form") ProductRequest form, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            model.addAttribute("productId", null);
            return "product-form";
        }
        Product created = service.create(form);
        redirect.addFlashAttribute("notice", "Product \"" + created.getName() + "\" was created.");
        return "redirect:/";
    }

    @GetMapping("/products/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", ProductRequest.from(service.findById(id)));
        model.addAttribute("productId", id);
        return "product-form";
    }

    @PostMapping("/products/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ProductRequest form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            model.addAttribute("productId", id);
            return "product-form";
        }
        service.update(id, form);
        redirect.addFlashAttribute("notice", "Product \"" + form.getName() + "\" was updated.");
        return "redirect:/";
    }

    @PostMapping("/products/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        Product product = service.findById(id);
        service.delete(id);
        redirect.addFlashAttribute("notice", "Product \"" + product.getName() + "\" was deleted.");
        return "redirect:/";
    }

    @ExceptionHandler(ProductNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(ProductNotFoundException ex, Model model) {
        common(model);
        model.addAttribute("message", ex.getMessage());
        return "not-found";
    }
}
