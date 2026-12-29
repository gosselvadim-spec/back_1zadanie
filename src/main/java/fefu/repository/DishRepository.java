package fefu.repository;

import fefu.Models.Dishes;
import fefu.Models.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DishRepository extends JpaRepository<Dishes, String> {

    @Override
    @EntityGraph(attributePaths = {"chef"})
    List<Dishes> findAll();

    @EntityGraph(attributePaths = {"chef"})
    List<Dishes> findAllByOwner(User owner);

    @EntityGraph(attributePaths = {"chef"})
    List<Dishes> findAllByStatus(String status);

    @EntityGraph(attributePaths = {"chef"})
    List<Dishes> findAllByOwnerAndStatus(User owner, String status);

    Optional<Dishes> findByIdAndOwner(String id, User owner);

    boolean existsByOwner_Id(Long ownerId);
}