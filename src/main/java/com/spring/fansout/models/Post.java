package com.spring.fansout.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "posts")
public class Post extends BaseEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(nullable = false)
    private Instant postCreatedAt;

//    public Post(String id, User author, String content) {
//        this.id = id;
//        this.author = author;
//        this.content = content;
//    }

    public Post(User author, String content){
        this.content = content;
        this.author = author;
    }


    @PrePersist
    void onCreate(){
        if(postCreatedAt == null) postCreatedAt = Instant.now();
    }



}
