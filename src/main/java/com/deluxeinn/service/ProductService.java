package com.deluxeinn.service;

import com.deluxeinn.model.Product;
import com.deluxeinn.repo.OrderItemRepository;
import com.deluxeinn.repo.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepo;
    private final OrderItemRepository orderItemRepo;

    public ProductService(ProductRepository productRepo, OrderItemRepository orderItemRepo) {
        this.productRepo = productRepo;
        this.orderItemRepo = orderItemRepo;
    }

    // Para administración: muestra todos
    public List<Product> listAll() {
        try {
            return productRepo.findAllByOrderByNameAsc();
        } catch (Exception e) {
            return productRepo.findAll();
        }
    }

    // Para ventas/visitas: solo activos
    public List<Product> listActive() {
        return productRepo.findByActiveTrueOrderByNameAsc();
    }

    public Product get(Long id) {
        return productRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + id));
    }

    @Transactional
    public Product save(Product p) {
        if (p.getName() != null) p.setName(p.getName().trim());
        if (p.getPrice() == null) p.setPrice(0.0);
        if (p.getActive() == null) p.setActive(true);
        return productRepo.save(p);
    }

    /** Eliminar: si tiene consumos => desactivar; si no, borrar duro */
    @Transactional
    public boolean deleteOrSoft(Long id) {
        long refs = orderItemRepo.countByProductId(id);
        Product p = get(id);
        if (refs > 0) {
            if (Boolean.TRUE.equals(p.getActive())) {
                p.setActive(false);
                productRepo.save(p);
            }
            return false; // no borrado duro, se desactivó
        }
        productRepo.deleteById(id);
        return true; // borrado duro
    }

    @Transactional
    public Product toggleActive(Long id) {
        Product p = get(id);
        p.setActive(!Boolean.TRUE.equals(p.getActive()));
        return productRepo.save(p);
    }
}
