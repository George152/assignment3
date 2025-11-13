package com.example.demo.dtos;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class PersonDTO {
    private UUID id;
    private String name;
    private String address;
    private Integer age;
    private Set<UUID> deviceIds;

    public PersonDTO() {
    }

    public PersonDTO(UUID id, String name, String address, int age) {
        this(id, name, address, age, null);
    }

    public PersonDTO(UUID id, String name, String address, int age, Set<UUID> deviceIds) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.age = age;
        this.deviceIds = deviceIds == null ? new HashSet<>() : new HashSet<>(deviceIds);
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public Set<UUID> getDeviceIds() {
        return deviceIds;
    }

    public void setDeviceIds(Set<UUID> deviceIds) {
        this.deviceIds = deviceIds == null ? new HashSet<>() : new HashSet<>(deviceIds);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        PersonDTO that = (PersonDTO) o;
        return Objects.equals(age, that.age) &&
                Objects.equals(name, that.name) &&
                Objects.equals(address, that.address) &&
                Objects.equals(deviceIds, that.deviceIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, address, age, deviceIds);
    }
}
