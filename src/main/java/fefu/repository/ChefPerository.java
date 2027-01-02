package fefu.repository;

import fefu.Models.Chef;
import fefu.Models.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChefPerository extends JpaRepository<Chef, String> {

    @Override
    @EntityGraph(attributePaths = {"activeDishes"})
    List<Chef> findAll();

    @EntityGraph(attributePaths = {"activeDishes"})
    List<Chef> findAllByOwner(User owner);

    @EntityGraph(attributePaths = {"activeDishes"})
    List<Chef> findAllByType(String type);

    @EntityGraph(attributePaths = {"activeDishes"})
    List<Chef> findAllByOwnerAndType(User owner, String type);

    Optional<Chef> findByIdAndOwner(String id, User owner);

    boolean existsByOwner_Id(Long ownerId);
}