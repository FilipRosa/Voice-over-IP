package asterisk.model;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@ToString
public class User {
    private long id;
    private String username;
    private String firstName;
    private String lastName;
    private String extension;
    private String sipPassword;
    private String displayName;
    private boolean enabled;
}
