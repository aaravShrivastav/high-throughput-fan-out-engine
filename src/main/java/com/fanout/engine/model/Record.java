package com.fanout.engine.model;

import java.util.Objects;

public final class Record {
    private final String id;
    private final String name;
    private final int age;

    private Record(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.age = builder.age;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public int age() {
        return age;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Record record)) {
            return false;
        }
        return age == record.age
                && Objects.equals(id, record.id)
                && Objects.equals(name, record.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, age);
    }

    @Override
    public String toString() {
        return "Record{"
                + "id='" + id + '\''
                + ", name='" + name + '\''
                + ", age=" + age
                + '}';
    }

    public static final class Builder {
        private String id;
        private String name;
        private Integer age;

        private Builder() {
        }

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder age(int age) {
            this.age = age;
            return this;
        }

        public Record build() {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Record.id must be present");
            }
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Record.name must be present");
            }
            if (age == null || age < 0) {
                throw new IllegalArgumentException("Record.age must be >= 0");
            }
            return new Record(this);
        }
    }
}
