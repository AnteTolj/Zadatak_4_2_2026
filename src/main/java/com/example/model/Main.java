package com.example.model;

import com.example.model.Company;
import com.example.model.Contract;
import com.example.model.Person;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class Main {
    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("mnPU");
        EntityManager em = emf.createEntityManager();

        try {
            em.getTransaction().begin();

            // stvaranje entiteta (demo koji koristi no-arg k'tore i settere)
            Person p1 = new Person();
            p1.setName("Ivan Horvat");
            Person p2 = new Person();
            p2.setName("Marija Kovač");

            Company c1 = new Company();
            c1.setName("ACME d.o.o.");
            Company c2 = new Company();
            c2.setName("Beta d.o.o.");

            Contract con1 = new Contract();
            con1.setStartDate(LocalDate.of(2025, 1, 1));
            con1.setDurationMonths(12);
            con1.setSalary(new BigDecimal("5000.00"));

            Contract con2 = new Contract();
            con2.setStartDate(LocalDate.of(2025, 3, 1));
            con2.setDurationMonths(6);
            con2.setSalary(new BigDecimal("3500.00"));

            // poveži entitete (osiguraj obostranu konzistentnost)
            p1.addContract(con1);
            p2.addContract(con1);
            p2.addContract(con2);

            c1.addContract(con1);
            c2.addContract(con2);

            // persist
            em.persist(p1);
            em.persist(p2);
            em.persist(c1);
            em.persist(c2);
            em.persist(con1);
            em.persist(con2);

            em.getTransaction().commit();

            // ispis osoba i kompanija u jednoj transakciji
            em.getTransaction().begin();
            List<Person> persons = em.createQuery("SELECT p FROM Person p", Person.class).getResultList();
            for (Person p : persons) {
                System.out.println("Person[id=" + p.getId() + ", name=" + p.getName() + "]");
                for (Contract c : p.getContracts()) {
                    String comps = c.getCompanies().stream()
                            .map(comp -> comp.getName() + "(id=" + comp.getId() + ")")
                            .collect(Collectors.joining(", "));
                    System.out.println("  Contract[id=" + c.getId()
                            + ", start=" + c.getStartDate()
                            + ", duration=" + c.getDurationMonths()
                            + ", salary=" + c.getSalary() + "]");
                    System.out.println("    Companies: " + (comps.isEmpty() ? "none" : comps));
                }
            }

            List<Company> companies = em.createQuery("SELECT c FROM Company c", Company.class).getResultList();
            for (Company co : companies) {
                System.out.println("Company[id=" + co.getId() + ", name=" + co.getName() + "]");
                for (Contract c : co.getContracts()) {
                    String ppl = c.getPersons().stream()
                            .map(person -> person.getName() + "(id=" + person.getId() + ")")
                            .collect(Collectors.joining(", "));
                    System.out.println("  Contract[id=" + c.getId()
                            + ", start=" + c.getStartDate()
                            + ", duration=" + c.getDurationMonths()
                            + ", salary=" + c.getSalary() + "]");
                    System.out.println("    Persons: " + (ppl.isEmpty() ? "none" : ppl));
                }
            }
            em.getTransaction().commit();

            // ažuriranje
            em.getTransaction().begin();
            Person managedP1 = em.find(Person.class, p1.getId());
            if (managedP1 != null) {
                managedP1.setName("Ivan I. Horvat");
            }
            em.getTransaction().commit();

            // konačno brisanje: ukloni veze iz obje strane, merge, flush, pa remove
            em.getTransaction().begin();
            Contract managedCon2 = em.find(Contract.class, con2.getId());
            if (managedCon2 != null) {
                // ukloni veze iz osoba (obostrano)
                Person[] personsArr = managedCon2.getPersons().toArray(new Person[0]);
                for (Person person : personsArr) {
                    person.getContracts().remove(managedCon2);
                    em.merge(person);
                }
                // ukloni veze iz kompanija (obostrano)
                Company[] companiesArr = managedCon2.getCompanies().toArray(new Company[0]);
                for (Company company : companiesArr) {
                    company.getContracts().remove(managedCon2);
                    em.merge(company);
                }

                em.flush();             // prisili brisanje redova u spojnim tablicama
                em.remove(managedCon2); // sada sigurno obriši ugovor
            }
            em.getTransaction().commit();

        } finally {
            if (em.isOpen()) em.close();
            if (emf.isOpen()) emf.close();
        }
    }
}