package fefu.repository;

import fefu.Models.Chef;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChefPerository extends JpaRepository<Chef, String> {

    @Override
    @EntityGraph(attributePaths = {"activeDishes"})
    List<Chef> findAll();
}