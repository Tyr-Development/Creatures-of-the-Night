package io.github.heatwaveqc.tyr.cotn.spell;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.phys.Vec3;

/** Bounded postfix expression for a Move direction. Only the final direction affects launch speed. */
record Aim(Vec3 look, Vec3 right, boolean sneaking, double health) {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Aim CHECK = new Aim(new Vec3(0, 0, 1), new Vec3(-1, 0, 0), false, 20);

    static void check(String expression) {
        // Stack types are independent of cast inputs. A zero result is checked at launch.
        CHECK.evaluate(expression);
    }

    Vec3 direction(String expression) {
        Vec3 result = evaluate(expression);
        if (result.lengthSqr() < 1e-8) throw new IllegalArgumentException("Move needs a nonzero direction.");
        return result.normalize();
    }

    private Vec3 evaluate(String expression) {
        if (expression.length() > 128) throw new IllegalArgumentException("Move allows 128 characters.");
        String[] tokens = expression.trim().split("\\s+");
        if (tokens.length > 32) throw new IllegalArgumentException("Move allows 32 tokens.");
        Deque<Object> stack = new ArrayDeque<>();
        for (String token : tokens) {
            Object value = switch (token) {
                case "look" -> look;
                case "up" -> UP;
                case "right" -> right;
                case "sneak" -> sneaking;
                case "health" -> health;
                case "+", "*", "<" -> {
                    Object b = pop(stack), a = pop(stack);
                    yield binary(token, a, b);
                }
                case "select" -> {
                    Object no = pop(stack), yes = pop(stack), condition = pop(stack);
                    if (!(condition instanceof Boolean test) || yes.getClass() != no.getClass()) {
                        throw new IllegalArgumentException("Use condition trueValue falseValue select with matching types.");
                    }
                    yield test ? yes : no;
                }
                default -> {
                    if (!token.matches("-?[0-9]+(\\.[0-9]+)?")) {
                        throw new IllegalArgumentException("Unknown Move token: " + token);
                    }
                    double number = Double.parseDouble(token);
                    if (Math.abs(number) > 32) throw new IllegalArgumentException("Constants must be between -32 and 32.");
                    yield number;
                }
            };
            stack.push(value);
        }
        if (stack.size() != 1 || !(stack.peek() instanceof Vec3 vector)) {
            throw new IllegalArgumentException("Move must produce exactly one vector.");
        }
        return vector;
    }

    private static Object pop(Deque<Object> stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Missing operand in Move.");
        return stack.pop();
    }

    private static Object binary(String token, Object a, Object b) {
        if (a instanceof Double x && b instanceof Double y) {
            return switch (token) {
                case "+" -> x + y;
                case "*" -> x * y;
                default -> x < y;
            };
        }
        if (token.equals("+") && a instanceof Vec3 x && b instanceof Vec3 y) return x.add(y);
        if (token.equals("*") && a instanceof Vec3 x && b instanceof Double y) return x.scale(y);
        throw new IllegalArgumentException("Incompatible operands for " + token);
    }
}
