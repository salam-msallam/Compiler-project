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

    // خطأ داخل القالب: يستخدم pageTitle الذي لم يتم تمريره
    @GetMapping
    public String listProducts(Model model) {
        model.addAttribute("products", products);
        return "products/list";
    }

    // خطأ داخل القالب: حقل غير موجود في Product
    @GetMapping("/add")
    public String showAddProductForm(Model model) {
        model.addAttribute("product", new Product());
        return "products/add";
    }

    // خطأ هنا: لا يوجد قالب بهذا الاسم
    @GetMapping("/details")
    public String productDetails(Model model) {
        model.addAttribute("product", new Product());
        return "products/detail";
    }
}
