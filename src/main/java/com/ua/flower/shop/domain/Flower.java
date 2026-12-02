package com.ua.flower.shop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Доменна модель: квітка (букет) у магазині.
 * З заняття 2.1 це JPA-сутність: Hibernate зберігає кожну квітку як рядок таблиці flowers.
 * Анотації JPA (jakarta.persistence) лише описують, як поля лягають у стовпці; анотацій Spring тут немає.
 */
@Entity
@Table(name = "flowers")
public class Flower {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id генерує сама БД (автоінкремент)
    private Long id;

    @Column(nullable = false)
    private String name;          // назва, напр. "Троянда Red Naomi"

    @Column(nullable = false)
    private String category;      // категорія: букет, композиція, у горщику (для фільтра)

    private String color;         // колір

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;     // ціна, грн

    @Column(name = "stems_count")
    private Integer stemsCount;   // кількість стебел

    private String season;        // сезон цвітіння

    @Column(name = "photo_url")
    private String photoUrl;      // фото (для картки)

    @Column(length = 2000)
    private String description;   // опис (для сторінки квітки)

    /** Конструктор без параметрів обов'язковий для JPA: Hibernate створює об'єкти сам. */
    public Flower() {
    }

    public Flower(Long id, String name, String category, String color, BigDecimal price,
                  Integer stemsCount, String season, String photoUrl, String description) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.color = color;
        this.price = price;
        this.stemsCount = stemsCount;
        this.season = season;
        this.photoUrl = photoUrl;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStemsCount() {
        return stemsCount;
    }

    public void setStemsCount(Integer stemsCount) {
        this.stemsCount = stemsCount;
    }

    public String getSeason() {
        return season;
    }

    public void setSeason(String season) {
        this.season = season;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
