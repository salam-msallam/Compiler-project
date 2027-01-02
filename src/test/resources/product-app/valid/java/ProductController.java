package com.compiler.controller;

import com.compiler.model.Product;
import com.compiler.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    // a. عرض المنتجات
    @GetMapping
    public String listProducts(Model model) {
        List<Product> products = productService.getAllProducts();
        model.addAttribute("products", products);
        model.addAttribute("pageTitle", "قائمة المنتجات");
        return "products/list";
    }

    // b. إضافة منتج: عرض النموذج ثم حفظه
    @GetMapping("/add")
    public String showAddProductForm(Model model) {
        model.addAttribute("product", new Product());
        return "products/add";
    }

    @PostMapping("/add")
    public String saveProduct(@ModelAttribute("product") Product product) {
        if (product.getPrice() < 0) {
            return "products/add";
        }
        productService.save(product);
        return "redirect:/products";
    }

    // c. عرض تفاصيل منتج
    @GetMapping("/details/{id}")
    public String productDetails(@PathVariable("id") int id, Model model) {
        Product product = productService.getProductById(id);
        if (product == null) {
            return "redirect:/products";
        }
        model.addAttribute("product", product);
        return "products/details";
    }
}
