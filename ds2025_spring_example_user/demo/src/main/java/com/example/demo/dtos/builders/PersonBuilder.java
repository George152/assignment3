package com.example.demo.dtos.builders;

import com.example.demo.dtos.PersonDTO;
import com.example.demo.dtos.PersonDetailsDTO;
import com.example.demo.entities.Person;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class PersonBuilder {

    private PersonBuilder() {
    }

    public static PersonDTO toPersonDTO(Person person) {
        Set<UUID> deviceIds = person.getDeviceIds() == null
                ? new HashSet<>()
                : new HashSet<>(person.getDeviceIds());

        return new PersonDTO(
                person.getId(),
                person.getName(),
                person.getAddress(),
                person.getAge(),
                deviceIds);
    }

    public static PersonDetailsDTO toPersonDetailsDTO(Person person) {
        PersonDetailsDTO dto = new PersonDetailsDTO(person.getId(), person.getName(), person.getAddress(),
                person.getAge());
        if (person.getDeviceIds() != null) {
            dto.setDeviceIds(new HashSet<>(person.getDeviceIds()));
        }
        return dto;
    }

    public static Person toEntity(PersonDetailsDTO personDetailsDTO) {
        Person person = new Person(personDetailsDTO.getName(),
                personDetailsDTO.getAddress(),
                personDetailsDTO.getAge());
        if (personDetailsDTO.getDeviceIds() != null) {
            person.setDeviceIds(new HashSet<>(personDetailsDTO.getDeviceIds()));
        }
        return person;
    }
}
