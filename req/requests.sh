#!/bin/bash

BASE_URL="http://localhost:8080"
ALICE="alice:secret"
BOB="bob:secret"
ADMIN="admin:admin123"

echo "=== 0. Регистрация пользователей ==="
curl -s -X POST $BASE_URL/auth/register -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"secret"}'
echo
curl -s -X POST $BASE_URL/auth/register -H "Content-Type: application/json" \
  -d '{"username":"bob","password":"secret"}'
echo
curl -s -X POST $BASE_URL/auth/register -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
echo -e "\n"

echo "=== 0.1 Ошибка: повторная регистрация alice (ожидаем 409) ==="
curl -s -X POST $BASE_URL/auth/register -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"secret"}'
echo -e "\n"

echo "=== 0.2 Ошибка: пустой логин/пароль (ожидаем 400) ==="
curl -s -X POST $BASE_URL/auth/register -H "Content-Type: application/json" \
  -d '{"username":"","password":""}'
echo -e "\n"

echo "=== 1. alice: создание повара (medium) ==="
CHEF_JSON=$(curl -s -u $ALICE -X POST $BASE_URL/chefs -H "Content-Type: application/json" \
  -d '{"name":"Иван", "type":"medium"}')
echo $CHEF_JSON
CHEF_ID=$(echo $CHEF_JSON | grep -o '"id":"[^"]*' | cut -d'"' -f4)
echo -e "Создан повар с ID: $CHEF_ID\n"

echo "=== 2. Ошибка: создание повара с неправильным типом (ожидаем 400) ==="
curl -s -u $ALICE -X POST $BASE_URL/chefs -H "Content-Type: application/json" \
  -d '{"name":"Вася", "type":"boss"}'
echo -e "\n"

echo "=== 3. alice: создание блюда для Ивана ==="
DISH_JSON=$(curl -s -u $ALICE -X POST $BASE_URL/dishes -H "Content-Type: application/json" \
  -d "{\"name\":\"Борщ\", \"chefId\":\"$CHEF_ID\"}")
echo $DISH_JSON
DISH_ID=$(echo $DISH_JSON | grep -o '"id":"[^"]*' | cut -d'"' -f4)
echo -e "Создано блюдо с ID: $DISH_ID\n"

echo "=== 4. alice: приготовление Борща ==="
curl -s -u $ALICE -X POST $BASE_URL/dishes/$DISH_ID/cook
echo -e "\n"

echo "=== 5. Ошибка: приготовить Борщ ещё раз (ожидаем 409) ==="
curl -s -u $ALICE -X POST $BASE_URL/dishes/$DISH_ID/cook
echo -e "\n"

echo "=== 6. alice: изменение названия блюда (PUT) ==="
curl -s -u $ALICE -X PUT $BASE_URL/dishes/$DISH_ID -H "Content-Type: application/json" \
  -d '{"name":"Суп Борщ"}'
echo -e "\n"

echo "=== 7. alice: создание и удаление блюда ==="
DEL_JSON=$(curl -s -u $ALICE -X POST $BASE_URL/dishes -H "Content-Type: application/json" \
  -d "{\"name\":\"Удаляемое\", \"chefId\":\"$CHEF_ID\"}")
DEL_ID=$(echo $DEL_JSON | grep -o '"id":"[^"]*' | cut -d'"' -f4)
curl -s -u $ALICE -X DELETE $BASE_URL/dishes/$DEL_ID
echo -e "\n"

echo "=== 8. Ошибка: удаление несуществующего блюда (ожидаем 400) ==="
curl -s -u $ALICE -X DELETE $BASE_URL/dishes/unknown_id
echo -e "\n"

echo "=== 9. alice: получение повара по ID ==="
curl -s -u $ALICE -X GET $BASE_URL/chefs/$CHEF_ID
echo -e "\n"

echo "=== 10. Изоляция: bob не видит поваров alice (ожидаем []) ==="
curl -s -u $BOB -X GET $BASE_URL/chefs
echo -e "\n"

echo "=== 11. Ошибка: bob пытается удалить повара alice (ожидаем 400) ==="
curl -s -u $BOB -X DELETE $BASE_URL/chefs/$CHEF_ID
echo -e "\n"

echo "=== 12. alice всё ещё видит своего повара ==="
curl -s -u $ALICE -X GET $BASE_URL/chefs
echo -e "\n"

echo "=== 13. Доступ без логина (ожидаем 401) ==="
curl -s -i $BASE_URL/chefs | head -n 1
echo -e "\n"

echo "=== 14. bob на /admin/users (ожидаем 403) ==="
curl -s -i -u $BOB $BASE_URL/admin/users | head -n 1
echo -e "\n"

echo "=== 15. admin на /admin/users (ожидаем 200, без password) ==="
curl -s -i -u $ADMIN $BASE_URL/admin/users | head -n 20
echo -e "\n"

echo "=== 16. Ошибка: bob пытается удалить пользователя через админку (ожидаем 403) ==="
curl -s -i -u $BOB -X DELETE $BASE_URL/admin/users/1 | head -n 1
echo -e "\n"

echo "=== 17. alice: удаление повара ==="
curl -s -u $ALICE -X DELETE $BASE_URL/chefs/$CHEF_ID
echo -e "\n"