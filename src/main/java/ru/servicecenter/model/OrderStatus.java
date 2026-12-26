package ru.servicecenter.model;

/** Жизненный цикл заказа на ремонт. */
public enum OrderStatus {
    NEW("Новый"),
    IN_PROGRESS("В работе"),
    READY("Готов"),
    DELIVERED("Выдан"),
    CANCELLED("Отменён");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Заказ приносит выручку, если он не отменён. */
    public boolean isRevenue() {
        return this != CANCELLED;
    }

    /** Заказ ещё не закрыт, если он в работе или ожидает выдачи. */
    public boolean isOpen() {
        return this == NEW || this == IN_PROGRESS || this == READY;
    }
}
