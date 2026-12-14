package org.firstinspires.ftc.teamcode;
import org.firstinspires.ftc.robotcore.external.Telemetry;

import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.Servo;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.util.ElapsedTime;

import android.os.SystemClock;

import java.lang.Thread;

@TeleOp(name = "Biobuzz", group = "StarterBot")
public class biobuzz extends OpMode {

    private DcMotor leftFrontDrive = null;
    private DcMotor rightFrontDrive = null;
    private CRServo leftBackDrive = null;
    private CRServo rightBackDrive = null;
    private DcMotorEx launcher = null;
    private Servo flowerServo = null;
    private DcMotor flowerSlide = null;
    private CRServo windmill = null;
    private CRServo flowerIntake = null;

    ElapsedTime timer = new ElapsedTime();

    double leftFrontPower;
    double rightFrontPower;
    double leftBackPower;
    double rightBackPower;

    int flowerState = 0;
    boolean invertCtrl = false;
    boolean flowerButtonPressed = false;
    boolean invertCtrlPressed = false;
    double triggerSum = 0;

    int flowerSlideBottom = 50; // Leaves buffer for the robot to drive around
    int flowerSlideTop = 1335;
    double flowerServoLowest = 0.87;
    double flowerServoLifted = 0.8;
    double flowerServoHighest = 0.2;
    double flowerServo45Deg = flowerServoLowest + (flowerServoHighest - flowerServoLowest) * 0.25;

    // Max possible RPM: 312 * 19.2 = 5990.4 RPM, velocity = RPM * 28 / 60
    double launcherVelocity = 3000 * 28.0 / 60.0;

    Telemetry.Item joystickItem;

    @Override
    public void init() {
        leftFrontDrive = hardwareMap.get(DcMotor.class, "frontLeft");
        rightFrontDrive = hardwareMap.get(DcMotor.class, "frontRight");
        leftBackDrive = hardwareMap.get(CRServo.class, "backLeft");
        rightBackDrive = hardwareMap.get(CRServo.class, "backRight");
        launcher = hardwareMap.get(DcMotorEx.class, "launcher");
        flowerServo = hardwareMap.get(Servo.class, "flowerServo");
        flowerSlide = hardwareMap.get(DcMotor.class, "flowerSlide");
        flowerIntake = hardwareMap.get(CRServo.class, "flowerIntake");
        windmill = hardwareMap.get(CRServo.class, "windmill");

        leftFrontDrive.setDirection(DcMotor.Direction.REVERSE);
        rightFrontDrive.setDirection(DcMotor.Direction.FORWARD);
        leftBackDrive.setDirection(DcMotor.Direction.FORWARD);
        rightBackDrive.setDirection(DcMotor.Direction.REVERSE);
        launcher.setDirection(DcMotor.Direction.FORWARD);
        flowerSlide.setDirection(DcMotor.Direction.REVERSE);
        flowerIntake.setDirection(CRServo.Direction.REVERSE);

        leftFrontDrive.setZeroPowerBehavior(BRAKE);
        rightFrontDrive.setZeroPowerBehavior(BRAKE);
        launcher.setZeroPowerBehavior(BRAKE);
    }

    @Override
    public void init_loop() {
    }

    @Override
    public void start() {
        flowerServo.setPosition(flowerServoLowest);
        flowerSlide.setPower(1);
        flowerSlide.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        flowerSlide.setTargetPosition(0);
        flowerSlide.setTargetPosition(flowerSlideBottom);
        flowerSlide.setMode(DcMotor.RunMode.RUN_TO_POSITION);
    }

    @Override
    public void loop() {
        if (invertCtrl) {
            mecanumDrive(gamepad1.left_stick_y, -gamepad1.left_stick_x, gamepad1.right_stick_x);
        } else {
            mecanumDrive(-gamepad1.left_stick_y, gamepad1.left_stick_x, gamepad1.right_stick_x);
        }

        if (gamepad1.ps) {
            if (!flowerButtonPressed) {
                flowerButtonPressed = true;
                if (flowerState == 0) {
                    flowerSlide.setTargetPosition(0);
                    flowerState = 1;
                } else if (flowerState == 1) {
                    flowerServo.setPosition(flowerServoLifted);
                    SystemClock.sleep(100);
                    flowerSlide.setTargetPosition(flowerSlideTop);
                    while (flowerSlide.isBusy()) {}
                    flowerServo.setPosition(flowerServo45Deg);
                    flowerState = 2;
                } else if (flowerState == 2) {
                    flowerServo.setPosition(flowerServoHighest);
                    flowerState = 3;
                } else if (flowerState == 3) {
                    flowerServo.setPosition(flowerServoLowest);
                    SystemClock.sleep(300);
                    flowerSlide.setTargetPosition(flowerSlideBottom);
                    flowerState = 0;
                }
            }
        } else {
            flowerButtonPressed = false;
        }

        triggerSum = gamepad1.left_trigger - gamepad1.right_trigger;
        flowerIntake.setPower(triggerSum > 0 ? 1.0 : 0.0);
        windmill.setPower(triggerSum < 0 ? -1 : (gamepad1.right_bumper ? 1.0 : 0.0));
        if (gamepad1.left_bumper) { // Launch
            launcher.setVelocity(launcherVelocity);
        } else { // Intake or Exhaust
            launcher.setPower(triggerSum);
        }

        if (gamepad1.left_stick_button || gamepad1.right_stick_button) {
            if (!invertCtrlPressed) {
                invertCtrlPressed = true;
                invertCtrl = !invertCtrl;
            }
        } else {
            invertCtrlPressed = false;
        }

        if (invertCtrl) {
            if (!gamepad1.isRumbling()) {
                gamepad1.runRumbleEffect(new Gamepad.RumbleEffect.Builder()
                        .addStep(1, 1, 1)
                        .addStep(0, 0, 499)
                        .build());
            }
        } else {
            gamepad1.stopRumble();
        }

        double actualLauncherVelocity = launcher.getVelocity();
        telemetry.addData(
                "Launcher Velocity",
                "%.1f%% (%.0f RPM)",
                actualLauncherVelocity / 2795.52 * 100,
                actualLauncherVelocity * 60.0 / 28.0
        );
        telemetry.update();
    }

    @Override
    public void stop() {
    }

    void mecanumDrive(double forward, double strafe, double rotate){
        double denominator = Math.max(Math.abs(forward) + Math.abs(strafe) + Math.abs(rotate), 1);

        leftFrontPower = (forward + strafe + rotate) / denominator;
        rightFrontPower = (forward - strafe - rotate) / denominator;
        leftBackPower = (forward - strafe + rotate) / denominator;
        rightBackPower = (forward + strafe - rotate) / denominator;

        leftFrontDrive.setPower(leftFrontPower);
        rightFrontDrive.setPower(rightFrontPower);
        leftBackDrive.setPower(leftBackPower);
        rightBackDrive.setPower(rightBackPower);
    }
}