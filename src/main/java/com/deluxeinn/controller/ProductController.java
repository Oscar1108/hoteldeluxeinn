package com.deluxeinn.controller;

import com.deluxeinn.model.Product;
import com.deluxeinn.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("products", service.listAll());
        return "products/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        Product p = new Product();
        // por defecto activo al crear
        p.setActive(true);
        model.addAttribute("product", p);
        model.addAttribute("title", "Nuevo producto");
        return "products/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("product", service.get(id));
        model.addAttribute("title", "Editar producto");
        return "products/form";
    }

    /** Guardar/Actualizar: el form usa th:action="@{/products/save}" */
    @PostMapping("/save")
    public String save(@ModelAttribute("product") Product product,
                       RedirectAttributes ra) {
        service.save(product);
        ra.addFlashAttribute("msg", "Producto guardado correctamente.");
        return "redirect:/products";
    }

    /** Borrar: si tiene consumos -> desactivar y avisar; si no, borrado físico */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        boolean hardDeleted = service.deleteOrSoft(id);
        if (hardDeleted) {
            ra.addFlashAttribute("msg", "Producto eliminado.");
        } else {
            ra.addFlashAttribute("msg", "El producto tiene consumos y fue DESACTIVADO para no aparecer en ventas.");
        }
        return "redirect:/products";
    }

    /** Activar/Desactivar manualmente */
    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes ra) {
        Product p = service.toggleActive(id);
        ra.addFlashAttribute("msg",
                Boolean.TRUE.equals(p.getActive()) ? "Producto activado." : "Producto desactivado.");
        return "redirect:/products";
    }
}
