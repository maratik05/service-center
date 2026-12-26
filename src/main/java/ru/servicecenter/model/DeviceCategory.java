package ru.servicecenter.model;

/** Категория устройства, сданного в ремонт. */
public enum DeviceCategory {
    SMARTPHONE("Смартфон"),
    LAPTOP("Ноутбук"),
    TABLET("Планшет"),
    PC("Компьютер"),
    OTHER("Другое");

    private final String label;

    DeviceCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
