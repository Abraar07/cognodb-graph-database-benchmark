package CongoDB;

import org.neo4j.driver.*;

public class CognoDBBasicQueries {

    public static void main(String[] args) {

        String uri = System.getenv("COGNODB_URI");
        String username = System.getenv("COGNODB_USERNAME");
        String password = System.getenv("COGNODB_PASSWORD");

        try (Driver driver = GraphDatabase.driver(
                uri,
                AuthTokens.basic(username, password))) {

            driver.verifyConnectivity();

            System.out.println("Connected to CognoDB!");

            try (Session session = driver.session()) {

                // 1. Count users
                var result = session.run(
                        "MATCH (u:User) RETURN count(u) AS count"
                );

                System.out.println(
                        "Users: " +
                                result.single()
                                        .get("count")
                                        .asLong()
                );


                // 2. Count relationships
                result = session.run(
                        "MATCH ()-[r:FRIEND]->() " +
                                "RETURN count(r) AS count"
                );

                System.out.println(
                        "Relationships: " +
                                result.single()
                                        .get("count")
                                        .asLong()
                );


                // 3. Point lookup
                result = session.run(
                        """
                        MATCH (u:User {user_id: 78849})
                        RETURN u
                        """
                );

                System.out.println(
                        "Point lookup:"
                );

                while (result.hasNext()) {

                    System.out.println(
                            result.next()
                                    .get("u")
                    );
                }


                // 4. 1-hop traversal
                result = session.run(
                        """
                        MATCH (u:User {user_id: 78849})
                              -[:FRIEND]->(v)
                        RETURN v
                        LIMIT 10
                        """
                );

                System.out.println(
                        "1-hop traversal:"
                );

                while (result.hasNext()) {

                    System.out.println(
                            result.next()
                                    .get("v")
                    );
                }


                // 5. 2-hop traversal
                result = session.run(
                        """
                        MATCH (u:User {user_id: 78849})
                              -[:FRIEND]->()
                              -[:FRIEND]->(v)
                        RETURN v
                        LIMIT 10
                        """
                );

                System.out.println(
                        "2-hop traversal:"
                );

                while (result.hasNext()) {

                    System.out.println(
                            result.next()
                                    .get("v")
                    );
                }


                // 6. 3-hop traversal
                result = session.run(
                        """
                        MATCH (u:User {user_id: 78849})
                              -[:FRIEND]->()
                              -[:FRIEND]->()
                              -[:FRIEND]->(v)
                        RETURN v
                        LIMIT 10
                        """
                );

                System.out.println(
                        "3-hop traversal:"
                );

                while (result.hasNext()) {

                    System.out.println(
                            result.next()
                                    .get("v")
                    );
                }


                // 7. Aggregation
                result = session.run(
                        """
                        MATCH (u:User)
                        RETURN count(u) AS users,
                               avg(u.age) AS averageAge
                        """
                );

                var record =
                        result.single();

                System.out.println(
                        "Aggregation:"
                );

                System.out.println(
                        "Users = " +
                                record.get("users")
                                        .asLong()
                );

                System.out.println(
                        "Average age = " +
                                record.get("averageAge")
                );


                // 8. Group-by
                result = session.run(
                        """
                        MATCH (u:User)
                        RETURN u.gender AS gender,
                               count(u) AS count
                        ORDER BY gender
                        """
                );

                System.out.println(
                        "Group-by gender:"
                );

                while (result.hasNext()) {

                    record = result.next();

                    System.out.println(
                            "gender=" +
                                    record.get("gender") +
                                    ", count=" +
                                    record.get("count")
                    );
                }
            }

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}