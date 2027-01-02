package com.compiler.controller;

import com.compiler.model.Product;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/products")
public class ProductController {

    private List<Product> products;

    // The template uses pageTitle, which the controller never passes.
    @GetMapping
    public String listProducts(Model model) {
        model.addAttribute("products", products);
        return "products/list";
    }

    // The template references a field missing from Product.
    @GetMapping("/add")
    public String showAddProductForm(Model model) {
        model.addAttribute("product", new Product());
        return "products/add";
    }

    // The returned template does not exist.
    @GetMapping("/details")
    public String productDetails(Model model) {
        model.addAttribute("product", new Product());
        return "products/detail";
    }
}
