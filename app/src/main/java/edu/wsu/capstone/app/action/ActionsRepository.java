package edu.wsu.capstone.app.action;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.query.Param;

public interface ActionsRepository extends JpaRepository<Actions, Integer> {
    // Method to search for an action using that actions name
    //Actions findByActionName(String actionName);

    // Method to get action_id in Actions by using the name of the action
    @NativeQuery("SELECT action_id FROM Actions WHERE action_name = :actionName LIMIT 1")
    Integer getActionIdByActionName(@Param("actionName") String actionName);
}
