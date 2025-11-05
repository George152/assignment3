package com.example.demo.services;


import com.example.demo.dtos.PersonDTO;
import com.example.demo.dtos.PersonDetailsDTO;
import com.example.demo.dtos.builders.PersonBuilder;
import com.example.demo.entities.Person;
import com.example.demo.handlers.exceptions.model.ResourceNotFoundException;
import com.example.demo.repositories.PersonRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PersonService {
    private static final Logger LOGGER = LoggerFactory.getLogger(PersonService.class);
    private final PersonRepository personRepository;

    @Autowired
    public PersonService(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    public List<PersonDTO> findPersons() {
        List<Person> personList = personRepository.findAll();
        return personList.stream()
                .map(PersonBuilder::toPersonDTO)
                .collect(Collectors.toList());
    }

    public PersonDetailsDTO findPersonById(UUID id) {
        Optional<Person> prosumerOptional = personRepository.findById(id);
        if (!prosumerOptional.isPresent()) {
            LOGGER.error("Person with id {} was not found in db", id);
            throw new ResourceNotFoundException(Person.class.getSimpleName() + " with id: " + id);
        }
        return PersonBuilder.toPersonDetailsDTO(prosumerOptional.get());
    }

    public UUID insert(PersonDetailsDTO personDTO) {
        Person person = PersonBuilder.toEntity(personDTO);
        person = personRepository.save(person);
        LOGGER.debug("Person with id {} was inserted in db", person.getId());
        return person.getId();
    }

    public void delete(UUID id) {
        Optional<Person> optionalPerson = personRepository.findById(id);

        if (!optionalPerson.isPresent()) {
            LOGGER.error("Person with id {} was not found in db", id);
            throw new ResourceNotFoundException(Person.class.getSimpleName() + " with id: " + id);
        }

        personRepository.delete(optionalPerson.get());
        LOGGER.debug("Person with id {} was deleted from db", id);
    }

    public UUID update(PersonDetailsDTO personDTO) {
        UUID id = personDTO.getId();
        Optional<Person> optionalPerson = personRepository.findById(id);

        if (!optionalPerson.isPresent()) {
            LOGGER.error("Person with id {} was not found in db", id);
            throw new ResourceNotFoundException(Person.class.getSimpleName() + " with id: " + id);
        }

        Person existingPerson = optionalPerson.get();

        // Update fields
        existingPerson.setName(personDTO.getName());
        existingPerson.setAddress(personDTO.getAddress());
        existingPerson.setAge(personDTO.getAge());

        // Save updated entity
        Person updatedPerson = personRepository.save(existingPerson);

        LOGGER.debug("Person with id {} was updated in db", updatedPerson.getId());
        return updatedPerson.getId();
    }

    public UUID partialUpdate(UUID id, PersonDetailsDTO personDTO) {
        Optional<Person> optionalPerson = personRepository.findById(id);

        if (!optionalPerson.isPresent()) {
            LOGGER.error("Person with id {} was not found in db", id);
            throw new ResourceNotFoundException(Person.class.getSimpleName() + " with id: " + id);
        }

        Person existingPerson = optionalPerson.get();

        // Update only non-null fields
        if (personDTO.getName() != null && !personDTO.getName().isBlank()) {
            existingPerson.setName(personDTO.getName());
        }
        if (personDTO.getAddress() != null && !personDTO.getAddress().isBlank()) {
            existingPerson.setAddress(personDTO.getAddress());
        }
        if (personDTO.getAge() != null && personDTO.getAge() >= 0) {
            existingPerson.setAge(personDTO.getAge());
        }

        // Save updated entity
        Person updatedPerson = personRepository.save(existingPerson);

        LOGGER.debug("Person with id {} was partially updated in db", updatedPerson.getId());
        return updatedPerson.getId();
    }


}
