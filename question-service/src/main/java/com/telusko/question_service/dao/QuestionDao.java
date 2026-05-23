package com.telusko.question_service.dao;

import com.telusko.question_service.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.swing.*;
import java.util.List;

@Repository
public interface QuestionDao extends JpaRepository<Question, Integer> {
    List<Question> findByCategory(String category); //Spring Data JPA reads the method name and automatically generates the SQL query for you. pattern -> findBy<FieldName>

    @Query(value = "select q.id from question q where q.category = :category order by rand() limit :numQ", nativeQuery = true)
    List<Integer> findRandomQuestionByCategory(
            @Param("category") String category,
            @Param("numQ") int numQ
    );
}
