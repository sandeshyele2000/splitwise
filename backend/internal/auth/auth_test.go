package auth

import "testing"

func TestPasswords(t *testing.T) {
	password := "correct horse battery staple"
	first, err := HashPassword(password)
	if err != nil {
		t.Fatal(err)
	}
	second, err := HashPassword(password)
	if err != nil {
		t.Fatal(err)
	}
	if first == second {
		t.Fatal("password salts must be random")
	}
	if !CheckPassword(first, password) || CheckPassword(first, "wrong password") || CheckPassword("invalid", password) {
		t.Fatal("password verification failed")
	}
	if _, err := HashPassword("short"); err == nil {
		t.Fatal("short password accepted")
	}
}

func TestTokens(t *testing.T) {
	first, err := Token()
	if err != nil {
		t.Fatal(err)
	}
	second, err := Token()
	if err != nil {
		t.Fatal(err)
	}
	if len(first) != 43 || first == second || len(TokenHash(first)) != 64 || TokenHash(first) == first {
		t.Fatal("invalid token generation")
	}
}
